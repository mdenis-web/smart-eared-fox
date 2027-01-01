package com.smartearedfox.presentation.dictation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import com.smartearedfox.domain.repository.VoiceSettingsRepository
import com.smartearedfox.presentation.components.Writer
import com.smartearedfox.speech.SpeechProblem
import com.smartearedfox.speech.SpeechRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DictationStep {
    /**
     * @property checked the text that gets more words, or null for a new dictation.
     * @property isForNote the words go to the note in the editor, where the user sees them and can undo.
     */
    class Listening(val recording: Recording, val checked: OpenedDraft?, val isForNote: Boolean) : DictationStep

    /** The user checks the text. */
    class Checking(val draft: OpenedDraft) : DictationStep
}

sealed interface DictationEvent {
    /** [problem] is null if there were no words. */
    data class NothingHeard(val problem: SpeechProblem?) : DictationEvent

    /** [words] are cleaned. The draft waits until they are in the note. */
    data class ForNote(val draft: VoiceDraft, val words: String) : DictationEvent

    data class Saved(val noteId: String, val pageId: String) : DictationEvent

    data class Deleted(val draft: VoiceDraft) : DictationEvent
}

/** From the tap on the microphone to the note: listening, checking, saving. */
@HiltViewModel
class DictationViewModel @Inject constructor(
    private val recorder: DraftRecorder,
    private val notes: DraftNotes,
    private val drafts: VoiceDraftRepository,
    private val trash: TrashRepository,
    private val settings: VoiceSettingsRepository,
    private val clock: Clock,
    pageRepository: PageRepository,
) : ViewModel() {
    private val write = Writer(viewModelScope)
    private val mutableStep = MutableStateFlow<DictationStep?>(null)
    private val mutableEvents = Channel<DictationEvent>(Channel.BUFFERED)

    val step: StateFlow<DictationStep?> = mutableStep.asStateFlow()
    val events: Flow<DictationEvent> = mutableEvents.receiveAsFlow()
    val pages: StateFlow<List<Page>> = pageRepository.pages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val language: StateFlow<String> = settings.settings.map { it.language }
        .stateIn(viewModelScope, SharingStarted.Eagerly, settings.settings.value.language)

    /** The latest dictation that was neither saved nor deleted. */
    val waiting: StateFlow<VoiceDraft?> = combine(drafts.drafts, step) { drafts, step ->
        drafts.firstOrNull().takeIf { step == null }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        recorder.prepare()
    }

    /** The app must already have the permission to record. */
    fun onRecord(pageId: String?, isForNote: Boolean = false) {
        if (step.value != null) return
        val language = settings.settings.value.language
        listen(
            VoiceDraft(UUID.randomUUID().toString(), pageId, "", language, clock.instant()),
            checked = null,
            isForNote,
        )
    }

    /** Adds more words to the text that is being checked. */
    fun onMore() {
        val checked = (step.value as? DictationStep.Checking)?.draft ?: return
        write { drafts.save(checked.edited()) }
        listen(checked.edited(), checked, isForNote = false)
    }

    private fun listen(draft: VoiceDraft, checked: OpenedDraft?, isForNote: Boolean) {
        val voice = settings.settings.value
        val request = SpeechRequest(voice.language, pages.value.map(Page::title), voice.silenceSeconds)
        val recording = recorder.start(draft, request)
        val listening = DictationStep.Listening(recording, checked, isForNote)
        mutableStep.value = listening
        viewModelScope.launch {
            val result = recording.result()
            val state = recording.state.value
            if (step.value !== listening) return@launch
            if (state.text.isBlank()) {
                mutableStep.value = checked?.let(DictationStep::Checking)
                mutableEvents.send(DictationEvent.NothingHeard(state.problem))
            } else if (isForNote) {
                mutableStep.value = null
                mutableEvents.send(DictationEvent.ForNote(result, notes.parse(state.text, voice.language).text))
            } else {
                mutableStep.value = DictationStep.Checking(
                    checked?.apply {
                        add(state.text, notes.parse(state.text, voice.language))
                    } ?: notes.open(result),
                )
            }
        }
    }

    /** Starts again in the other language. What was heard in the wrong one goes to the trash. */
    fun onLanguageSelect(language: String, firstPageTitle: String) {
        val listening = step.value as? DictationStep.Listening ?: return
        if (language == settings.settings.value.language) return
        settings.change(settings.settings.value.copy(language = language))
        write {
            notes.forget(listening.recording, firstPageTitle)
            val before = listening.recording.before
            val draft = if (listening.checked == null) before.copy(speechLang = language) else before
            listen(draft, listening.checked, listening.isForNote)
        }
    }

    /** Goes back to what was before the recording. New words go to the trash, if there were any. */
    fun onCancel(firstPageTitle: String) {
        val listening = step.value as? DictationStep.Listening ?: return
        mutableStep.value = null
        write {
            val deleted = notes.forget(listening.recording, firstPageTitle)
            mutableStep.value = listening.checked?.let(DictationStep::Checking)
            if (deleted != null && listening.checked == null &&
                !listening.isForNote
            ) {
                mutableEvents.send(DictationEvent.Deleted(deleted))
            }
        }
    }

    /** Also brings back a deleted draft. */
    fun onOpen(draft: VoiceDraft) {
        if (step.value != null) return
        write {
            drafts.save(draft)
            mutableStep.value = DictationStep.Checking(notes.open(draft))
        }
    }

    /** Saves the changes, but not the note. */
    fun onKeep() {
        val draft = (step.value as? DictationStep.Checking)?.draft?.edited() ?: return
        write { drafts.save(draft) }
    }

    /** The draft stays and waits. */
    fun onClose() {
        onKeep()
        mutableStep.value = null
    }

    fun onSave(firstPageTitle: String) {
        val draft = (step.value as? DictationStep.Checking)?.draft?.edited() ?: return
        mutableStep.value = null
        write {
            notes.confirm(draft, firstPageTitle)?.let { mutableEvents.send(DictationEvent.Saved(it.id, it.pageId)) }
        }
    }

    fun onDelete(firstPageTitle: String) {
        val draft = (step.value as? DictationStep.Checking)?.draft?.edited() ?: return
        mutableStep.value = null
        write {
            notes.delete(draft, firstPageTitle)
            mutableEvents.send(DictationEvent.Deleted(draft))
        }
    }

    fun onNoteDelete(noteId: String) = write { trash.deleteNote(noteId) }
}
