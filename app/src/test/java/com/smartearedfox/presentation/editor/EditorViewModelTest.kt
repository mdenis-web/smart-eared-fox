package com.smartearedfox.presentation.editor

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    private val notes = FakeNotes()
    private val state = SavedStateHandle()
    private val editor by lazy { EditorViewModel(state, notes, notes, notes) }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `new note is created once, and only with text`() = runTest {
        editor.onNew(PAGE)
        editor.onSave()
        assertEquals(emptyMap<String, String>(), notes.bodies())
        write("a")
        editor.onSave()
        write("ab")
        editor.onSave()
        editor.onClose {}
        assertEquals(mapOf("1" to "ab"), notes.bodies())
        assertNull(editor.opened.value)
    }

    @Test
    fun `closing saves the last text even if the previous save is still running`() = runTest {
        editor.onNew(PAGE)
        notes.gate = CompletableDeferred()
        write("a")
        editor.onSave()
        write("ab")
        editor.onClose {}
        editor.onNew(PAGE)
        write("other")
        editor.onSave()
        notes.gate?.complete(Unit)
        assertEquals(mapOf("1" to "ab", "2" to "other"), notes.bodies())
    }

    @Test
    fun `note opens again after the process is restarted`() = runTest {
        editor.onNew(PAGE)
        write("text")
        editor.onSave()
        val restarted = EditorViewModel(state, notes, notes, notes)
        assertEquals("text", restarted.opened.value?.body?.text.toString())
        assertEquals("Ideas", restarted.opened.value?.pageTitle)
        restarted.onClose {}
        assertNull(EditorViewModel(state, notes, notes, notes).opened.value)
    }

    @Test
    fun `untouched note is not written`() = runTest {
        val note = notes.add("p", "Title", "text")
        editor.onOpen(note, PAGE)
        editor.onSave()
        editor.onClose {}
        assertEquals(0, notes.edits)
    }

    @Test
    fun `emptied note goes to the trash with its last text`() = runTest {
        val note = notes.add("p", "", "text")
        val trashed = mutableListOf<String>()
        editor.onOpen(note, PAGE)
        write(" ")
        editor.onSave()
        editor.onClose(trashed::add)
        assertEquals(listOf(note.id), trashed)
        assertEquals(listOf(note.id), notes.deleted)
        assertEquals(mapOf(note.id to "text"), notes.bodies())
        editor.onRestore(note.id, PAGE.id)
        assertEquals(emptyList<String>(), notes.deleted)
    }

    @Test
    fun `dictated words are added at the cursor and then leave the draft`() = runTest {
        editor.onNew(PAGE)
        write("Купить и сыр")
        checkNotNull(editor.opened.value).body.edit { selection = TextRange("Купить".length) }
        editor.onDictated(DRAFT, "молоко")
        assertEquals(mapOf("1" to "Купить молоко и сыр"), notes.bodies())
        assertEquals(listOf("d" to "1"), notes.dictated)
        editor.onDictated(DRAFT, "хлеб")
        assertEquals("Купить молоко хлеб и сыр", notes.bodies()["1"])
    }

    @Test
    fun `dictated words do not replace the selected text`() = runTest {
        editor.onNew(PAGE)
        write("Купить молоко")
        checkNotNull(editor.opened.value).body.edit { selection = TextRange(0, length) }
        editor.onDictated(DRAFT, "и хлеб")
        assertEquals(mapOf("1" to "Купить молоко и хлеб"), notes.bodies())
    }

    private fun write(text: String) = checkNotNull(editor.opened.value).body.setTextAndPlaceCursorAtEnd(text)

    private class FakeNotes :
        NoteRepository,
        TrashRepository,
        VoiceDraftRepository {
        private val notes = linkedMapOf<String, Note>()
        val deleted = mutableListOf<String>()
        var edits = 0
        var gate: CompletableDeferred<Unit>? = null
        val dictated = mutableListOf<Pair<String, String>>()
        override val trash = emptyFlow<Trash>()
        override val drafts = emptyFlow<List<VoiceDraft>>()

        override suspend fun addToNote(draftId: String, noteId: String) {
            dictated += draftId to noteId
        }

        override suspend fun save(draft: VoiceDraft) = Unit

        override suspend fun confirm(draftId: String, pageId: String, title: String, body: String): Note? = null

        override suspend fun delete(draftId: String) = Unit

        fun bodies() = notes.mapValues { it.value.body }

        override fun notes(pageId: String): Flow<List<Note>> = emptyFlow()

        override suspend fun find(id: String) = notes[id]

        override suspend fun add(pageId: String, title: String, body: String): Note {
            gate?.await()
            val id = "${notes.size + 1}"
            return Note(id, pageId, title, body, null, null, Instant.EPOCH, Instant.EPOCH).also { notes[id] = it }
        }

        override suspend fun edit(id: String, title: String, body: String) {
            edits++
            notes[id] = notes.getValue(id).copy(title = title, body = body)
        }

        override suspend fun deleteNote(id: String) {
            deleted += id
        }

        override suspend fun restoreNote(id: String, toPageId: String) {
            deleted -= id
        }

        override suspend fun check(id: String, offset: Int, isChecked: Boolean) = Unit

        override suspend fun move(id: String, toPageId: String) = Unit

        override suspend fun deletePage(id: String) = Unit

        override suspend fun restorePage(id: String) = Unit

        override suspend fun erase(before: Instant) = Unit
    }

    private companion object {
        val DRAFT = VoiceDraft("d", "p", "э-э молоко", "ru", Instant.EPOCH)
        val PAGE = Page("p", "Ideas", PageColor.SAGE, false, Instant.EPOCH, Instant.EPOCH)
    }
}
