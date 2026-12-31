package com.smartearedfox.presentation.pages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.SharedFileRepository
import com.smartearedfox.domain.repository.TrashRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/** What can be done with a note on its page. */
@HiltViewModel
class NoteViewModel @Inject constructor(
    private val notes: NoteRepository,
    private val trash: TrashRepository,
    private val files: SharedFileRepository,
) : ViewModel() {
    fun onCheck(note: Note, offset: Int, isChecked: Boolean) {
        viewModelScope.launch { notes.check(note.id, offset, isChecked) }
    }

    /** Call with the page of the note to undo. */
    fun onMove(note: Note, toPageId: String) {
        viewModelScope.launch { notes.move(note.id, toPageId) }
    }

    fun onDelete(note: Note) {
        viewModelScope.launch { trash.deleteNote(note.id) }
    }

    /** [onReady] gets the address of the file, or null if it could not be written. */
    fun onFileShare(file: MarkdownFile, onReady: (String?) -> Unit) {
        viewModelScope.launch { onReady(files.write(file)) }
    }

    fun onRestore(note: Note) {
        viewModelScope.launch { trash.restoreNote(note.id, note.pageId) }
    }
}
