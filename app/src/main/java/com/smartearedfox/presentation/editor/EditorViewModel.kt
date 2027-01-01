package com.smartearedfox.presentation.editor

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.repository.VoiceDraftRepository
import com.smartearedfox.presentation.components.Writer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val KEY_PAGE = "page"
private const val KEY_PAGE_TITLE = "pageTitle"
private const val KEY_NOTE = "note"

/** The note that is being written. */
class OpenedNote(val pageId: String, val pageTitle: String, note: Note? = null) {
    val title = TextFieldState(note?.title.orEmpty())
    val body = TextFieldState(note?.body.orEmpty())

    /** Null until a new note is saved for the first time. */
    internal var id: String? = note?.id
    internal var saved: NoteText = text()

    internal fun text() = NoteText(title.text.trim().toString(), body.text.toString())
}

internal data class NoteText(val title: String, val body: String) {
    val isBlank get() = title.isBlank() && body.isBlank()
}

/** Saves the text while it is written, so there is nothing to lose when the app is closed by the system. */
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val state: SavedStateHandle,
    private val notes: NoteRepository,
    private val trash: TrashRepository,
    private val drafts: VoiceDraftRepository,
) : ViewModel() {
    private val write = Writer(viewModelScope)
    private val mutableOpened = MutableStateFlow<OpenedNote?>(null)

    /** Null when the editor is closed. */
    val opened: StateFlow<OpenedNote?> = mutableOpened.asStateFlow()

    init {
        // The system has closed the app: the text is in the database.
        state.get<String>(KEY_PAGE)?.let { open(it, state.get<String>(KEY_PAGE_TITLE).orEmpty(), state[KEY_NOTE]) }
    }

    fun onNew(page: Page) = open(page.id, page.title, noteId = null)

    fun onOpen(note: Note, page: Page) = open(page.id, page.title, note.id)

    private fun open(pageId: String, pageTitle: String, noteId: String?) {
        viewModelScope.launch {
            val note = noteId?.let { write.after { notes.find(it) } }
            state[KEY_PAGE] = pageId
            state[KEY_PAGE_TITLE] = pageTitle
            state[KEY_NOTE] = note?.id
            mutableOpened.value = OpenedNote(pageId, pageTitle, note)
        }
    }

    fun onSave() {
        val note = opened.value ?: return
        val text = note.text()
        write { save(note, text) }
    }

    /** Adds the cleaned [words] of [draft] at the cursor. The draft is removed only after the note is saved. */
    fun onDictated(draft: VoiceDraft, words: String) {
        val note = opened.value ?: return
        note.body.insertWords(words)
        val text = note.text()
        write {
            save(note, text)
            note.id?.let { drafts.addToNote(draft.id, it) }
        }
    }

    /** An emptied note goes to the trash, and [onTrashed] gets its id. */
    fun onClose(onTrashed: (String) -> Unit) {
        val note = opened.value ?: return
        val text = note.text()
        listOf(KEY_PAGE, KEY_PAGE_TITLE, KEY_NOTE).forEach { state.remove<String>(it) }
        mutableOpened.value = null
        write {
            save(note, text)
            val id = note.id
            if (text.isBlank && id != null) {
                trash.deleteNote(id)
                onTrashed(id)
            }
        }
    }

    fun onRestore(noteId: String, pageId: String) = write { trash.restoreNote(noteId, pageId) }

    /** Empty text is not saved, so the last one can be returned from the trash. */
    private suspend fun save(note: OpenedNote, text: NoteText) {
        if (text.isBlank || text == note.saved) return
        val id = note.id
        if (id == null) {
            note.id = notes.add(note.pageId, text.title, text.body).id
            if (opened.value === note) state[KEY_NOTE] = note.id
        } else {
            notes.edit(id, text.title, text.body)
        }
        note.saved = text
    }
}
