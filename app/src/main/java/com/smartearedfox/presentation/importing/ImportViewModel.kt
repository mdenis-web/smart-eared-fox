package com.smartearedfox.presentation.importing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.ImportRepository
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.PickedFile
import com.smartearedfox.domain.repository.PickedFileRepository
import com.smartearedfox.domain.repository.TrashRepository
import com.smartearedfox.domain.usecase.toImport
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ImportEvent {
    /** @property noteIds null if the whole page is new. */
    data class Added(val pageId: String, val count: Int, val noteIds: List<String>?) : ImportEvent

    data class Failed(val reason: PickedFile) : ImportEvent
}

/** From the chosen file to the notes. Nothing is saved until the user says where to put them. */
@HiltViewModel
class ImportViewModel @Inject constructor(
    private val files: PickedFileRepository,
    private val imports: ImportRepository,
    private val trash: TrashRepository,
    pageRepository: PageRepository,
) : ViewModel() {
    private val mutableFile = MutableStateFlow<ImportedFile?>(null)
    private val mutableEvents = Channel<ImportEvent>(Channel.BUFFERED)

    /** Waits for the choice of a page. */
    val file: StateFlow<ImportedFile?> = mutableFile.asStateFlow()
    val events: Flow<ImportEvent> = mutableEvents.receiveAsFlow()
    val pages: StateFlow<List<Page>> = pageRepository.pages.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun onFile(address: String) {
        viewModelScope.launch {
            when (val picked = files.read(address)) {
                is PickedFile.Text -> mutableFile.value = picked.file.toImport()
                else -> mutableEvents.send(ImportEvent.Failed(picked))
            }
        }
    }

    fun onDismiss() {
        mutableFile.value = null
    }

    /** Null is for a new page. */
    fun onPageSelect(pageId: String?) {
        val file = file.value ?: return
        mutableFile.value = null
        viewModelScope.launch {
            val added = if (pageId == null) {
                val color = PageColor.entries[pages.value.size % PageColor.entries.size]
                ImportEvent.Added(imports.addPage(file.title, color, file.notes), file.notes.size, noteIds = null)
            } else {
                ImportEvent.Added(pageId, file.notes.size, imports.add(pageId, file.notes))
            }
            mutableEvents.send(added)
        }
    }

    /** What was added goes to the trash. */
    fun onUndo(added: ImportEvent.Added) {
        viewModelScope.launch {
            added.noteIds?.forEach { trash.deleteNote(it) } ?: trash.deletePage(added.pageId)
        }
    }
}
