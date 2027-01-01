package com.smartearedfox.presentation.dictation

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.model.VoiceSettings
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import com.smartearedfox.domain.repository.VoiceSettingsRepository
import com.smartearedfox.speech.SpeechPhase
import com.smartearedfox.speech.SpeechProblem
import com.smartearedfox.speech.SpeechRecognizer
import com.smartearedfox.speech.SpeechRequest
import com.smartearedfox.speech.SpeechSession
import com.smartearedfox.speech.SpeechState
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The draft is written outside the screen, in real threads, so the tests wait for the results. */
@OptIn(ExperimentalCoroutinesApi::class)
class DictationViewModelTest {
    private val recognizer = FakeRecognizer()
    private val notebook = FakeNotebook()
    private val settings = FakeSettings()
    private val viewModel by lazy {
        DictationViewModel(
            recorder = DraftRecorder(recognizer, notebook),
            notes = DraftNotes(notebook, notebook, notebook, settings),
            drafts = notebook,
            trash = notebook,
            settings = settings,
            clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
            pageRepository = notebook,
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    /** The background threads must be done with the main one before it is gone. */
    @After
    fun tearDown() {
        runBlocking { viewModel.viewModelScope.coroutineContext.job.cancelAndJoin() }
        Dispatchers.resetMain()
    }

    @Test
    fun `words are in the draft while the user speaks`() = test {
        viewModel.onRecord("work")
        recognizer.say("купить")
        val draft = notebook.drafts.first { it.isNotEmpty() }.single()
        assertEquals(listOf("work", "купить", "ru"), listOf(draft.pageId, draft.text, draft.speechLang))
        assertNull(viewModel.waiting.value)
    }

    @Test
    fun `dictation becomes a note only after the user says so`() = test {
        val draft = dictate("Э-э, запиши в идеи купить купить молоко.")
        assertEquals("ideas", draft.pageId)
        assertEquals("Купить молоко.", draft.body.text.toString())
        assertEquals(emptyList<Note>(), notebook.notes)
        draft.title.setTextAndPlaceCursorAtEnd("Магазин")
        viewModel.onSave("Notes")
        assertEquals(DictationEvent.Saved("note 1", "ideas"), viewModel.events.first())
        val note = notebook.notes.single()
        assertEquals(listOf("Магазин", "Купить молоко."), listOf(note.title, note.body))
        assertEquals("Э-э, запиши в идеи купить купить молоко.", note.transcript)
        assertEquals(emptyList<VoiceDraft>(), notebook.drafts.value)
    }

    @Test
    fun `removed words come back, but never over the changes of the user`() = test {
        val draft = dictate("Ммм, купить молоко.")
        draft.bringBack()
        assertEquals("Ммм, купить молоко.", draft.body.text.toString())
        assertNull(draft.removed)
        viewModel.onClose()
        val other = dictate("Ммм, купить сыр.")
        other.body.setTextAndPlaceCursorAtEnd("Купить два сыра.")
        assertNull(other.removed)
        other.bringBack()
        assertEquals("Купить два сыра.", other.body.text.toString())
    }

    @Test
    fun `more words are added to the changed text`() = test {
        val draft = dictate("Купить молоко.")
        draft.body.setTextAndPlaceCursorAtEnd("Купить козье молоко.")
        viewModel.onMore()
        recognizer.say("Э-э, и хлеб.", SpeechPhase.DONE)
        assertEquals("Купить козье молоко. И хлеб.", checking().body.text.toString())
        checking().bringBack()
        assertEquals("Купить козье молоко. Э-э, и хлеб.", checking().body.text.toString())
        viewModel.onSave("Notes")
        viewModel.events.first()
        assertEquals("Купить молоко. Э-э, и хлеб.", notebook.notes.single().transcript)
    }

    @Test
    fun `closed check waits and opens with the changes`() = test {
        dictate("Купить молоко.").body.setTextAndPlaceCursorAtEnd("Купить сыр.")
        viewModel.onClose()
        val waiting = checkNotNull(viewModel.waiting.first { it != null })
        viewModel.onOpen(waiting)
        assertEquals("Купить сыр.", checking().body.text.toString())
        assertEquals(emptyList<Note>(), notebook.notes)
    }

    @Test
    fun `silence leaves nothing behind`() = test {
        viewModel.onRecord("work")
        recognizer.say("", SpeechPhase.DONE, SpeechProblem.MICROPHONE_BUSY)
        assertEquals(DictationEvent.NothingHeard(SpeechProblem.MICROPHONE_BUSY), viewModel.events.first())
        assertNull(viewModel.step.value)
        assertEquals(emptyList<VoiceDraft>(), notebook.drafts.value)
    }

    @Test
    fun `deleted dictation is in the trash and can be returned`() = test {
        dictate("Купить молоко.")
        viewModel.onDelete("Notes")
        val event = viewModel.events.first() as DictationEvent.Deleted
        assertEquals(listOf("note 1"), notebook.deleted)
        assertEquals(emptyList<VoiceDraft>(), notebook.drafts.value)
        viewModel.onOpen(event.draft)
        assertEquals("Купить молоко.", checking().body.text.toString())
        assertEquals(1, notebook.drafts.value.size)
    }

    @Test
    fun `cancelled words go to the trash, and cancelled addition changes nothing`() = test {
        viewModel.onRecord("work")
        recognizer.say("купить")
        viewModel.onCancel("Notes")
        viewModel.events.first()
        assertEquals(listOf("note 1"), notebook.deleted)
        assertTrue(recognizer.isCancelled)

        dictate("Купить молоко.")
        viewModel.onMore()
        recognizer.say("и хлеб")
        viewModel.onCancel("Notes")
        assertEquals("Купить молоко.", checking().body.text.toString())
        viewModel.onClose()
        assertEquals("Купить молоко.", notebook.drafts.value.single().text)
    }

    @Test
    fun `other language starts the recording again and keeps what was checked`() = test {
        dictate("Купить молоко.")
        viewModel.onMore()
        recognizer.say("энд бред")
        viewModel.onLanguageSelect("en", "Notes")
        viewModel.language.first { it == "en" }
        notebook.changes.first { it > 0 }
        assertEquals(listOf("note 1"), notebook.deleted)
        recognizer.requests.first { it.size == THREE }
        assertEquals("en", recognizer.requests.value.last().language)
        recognizer.say("Um, and bread.", SpeechPhase.DONE)
        assertEquals("Купить молоко. And bread.", checking().body.text.toString())
        assertEquals("ru", notebook.drafts.value.single().speechLang)
    }

    @Test
    fun `words for the editor are cleaned and wait in the draft`() = test {
        viewModel.onRecord("work", isForNote = true)
        recognizer.say("Э-э, запиши в идеи молоко.", SpeechPhase.DONE)
        val event = viewModel.events.first() as DictationEvent.ForNote
        assertEquals("Запиши в идеи молоко.", event.words)
        assertEquals(listOf(event.draft), notebook.drafts.value)
        assertEquals("Э-э, запиши в идеи молоко.", event.draft.text)
        assertNull(viewModel.step.value)
    }

    @Test
    fun `notebook without pages gets one`() = test {
        notebook.pages.value = emptyList()
        dictate("Купить молоко.")
        viewModel.onSave("Notes")
        viewModel.events.first()
        assertEquals("Notes", notebook.pages.value.single().title)
    }

    @Test
    fun `cleaning can be off`() = test {
        settings.settings.value = VoiceSettings("ru", isCleaning = false)
        assertEquals("Э-э, купить.", dictate("Э-э, купить.").body.text.toString())
        assertFalse(notebook.drafts.value.isEmpty())
    }

    private suspend fun dictate(text: String): OpenedDraft {
        viewModel.onRecord("work")
        recognizer.say(text, SpeechPhase.DONE)
        return checking()
    }

    private suspend fun checking() = (
        viewModel.step.first {
            it is DictationStep.Checking
        } as DictationStep.Checking
        ).draft

    private fun test(body: suspend () -> Unit) = runBlocking { withTimeout(TIMEOUT_MS) { body() } }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        const val THREE = 3
    }
}

private class FakeRecognizer : SpeechRecognizer {
    private var state = MutableStateFlow(SpeechState())
    val requests = MutableStateFlow(emptyList<SpeechRequest>())
    var isCancelled = false
        private set

    fun say(text: String, phase: SpeechPhase = SpeechPhase.LISTENING, problem: SpeechProblem? = null) {
        state.value = SpeechState(phase, ready = text, problem = problem)
    }

    override fun prepare() = Unit

    override fun release() = Unit

    override fun listen(request: SpeechRequest): SpeechSession {
        val session = MutableStateFlow(SpeechState()).also { state = it }
        requests.value += request
        return object : SpeechSession {
            override val state = session

            override fun stop() = Unit

            override fun cancel() {
                isCancelled = true
            }
        }
    }
}

private class FakeSettings : VoiceSettingsRepository {
    override val settings = MutableStateFlow(VoiceSettings("ru"))

    override fun change(settings: VoiceSettings) {
        this.settings.value = settings
    }
}

private class FakeNotebook :
    PageRepository,
    TrashRepository,
    VoiceDraftRepository {
    val notes = mutableListOf<Note>()
    val deleted = mutableListOf<String>()
    val changes = MutableStateFlow(0)
    override val drafts = MutableStateFlow(emptyList<VoiceDraft>())
    override val pages = MutableStateFlow(listOf(page("work", "Работа"), page("ideas", "Идеи")))
    override val trash = emptyFlow<Trash>()

    override suspend fun save(draft: VoiceDraft) {
        drafts.value = listOf(draft) + drafts.value.filter { it.id != draft.id }
    }

    override suspend fun confirm(draftId: String, pageId: String, title: String, body: String): Note? {
        val draft = drafts.value.find { it.id == draftId } ?: return null
        delete(draftId)
        val id = "note ${notes.size + 1}"
        return Note(
            id,
            pageId,
            title,
            body,
            draft.text,
            draft.speechLang,
            Instant.EPOCH,
            Instant.EPOCH,
        ).also(notes::add)
    }

    override suspend fun addToNote(draftId: String, noteId: String) = delete(draftId)

    override suspend fun delete(draftId: String) {
        drafts.value = drafts.value.filter { it.id != draftId }
    }

    override suspend fun deleteNote(id: String) {
        deleted += id
        changes.value++
    }

    override suspend fun add(title: String, color: PageColor) = page(title, title).also { pages.value += it }

    override suspend fun addFirst(title: String, color: PageColor) = Unit

    override suspend fun edit(id: String, title: String, color: PageColor) = Unit

    override suspend fun setPinned(id: String, isPinned: Boolean) = Unit

    override suspend fun reorder(ids: List<String>) = Unit

    override suspend fun deletePage(id: String) = Unit

    override suspend fun restorePage(id: String) = Unit

    override suspend fun restoreNote(id: String, toPageId: String) = Unit

    override suspend fun erase(before: Instant) = Unit

    private companion object {
        fun page(id: String, title: String) = Page(id, title, PageColor.SAGE, false, Instant.EPOCH, Instant.EPOCH)
    }
}
