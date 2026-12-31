package com.smartearedfox.presentation.pages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.NotebookTitleRepository
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val KEY_SELECTED = "selected"
private const val STOP_DELAY_MS = 5_000L

/** @property selected null only when there are no pages. */
data class PagesState(val pages: List<Page>, val selected: Page?, val notes: List<Note>)

enum class Move(val step: Int) { BACK(-1), FORWARD(1) }

/** The new order of pages, or null at the end of the row. Pinned pages stay before the others. */
internal fun List<Page>.moved(id: String, move: Move): List<String>? {
    val from = indexOfFirst { it.id == id }
    val neighbor = getOrNull(from + move.step)
    if (from < 0 || neighbor == null || neighbor.isPinned != this[from].isPinned) return null
    return map(Page::id).toMutableList().apply { add(from + move.step, removeAt(from)) }
}

@HiltViewModel
class PagesViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val pageRepository: PageRepository,
    private val noteRepository: NoteRepository,
    private val trashRepository: TrashRepository,
    private val titleRepository: NotebookTitleRepository,
) : ViewModel() {
    val notebookTitle: StateFlow<String?> = titleRepository.title

    /** Null until the pages are read. The first page is open if the selected one is gone. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<PagesState?> =
        combine(pageRepository.pages, saved.getStateFlow<String?>(KEY_SELECTED, null)) { pages, id ->
            PagesState(pages, pages.find { it.id == id } ?: pages.firstOrNull(), emptyList())
        }.flatMapLatest { state ->
            val notes = state.selected?.let { noteRepository.notes(it.id) } ?: flowOf(emptyList())
            notes.map { state.copy(notes = it) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_DELAY_MS), null)

    /** A new notebook starts with one page, so there is a place for the first note. */
    fun onOpen(firstPageTitle: String) {
        viewModelScope.launch { pageRepository.addFirst(firstPageTitle, PageColor.ORANGE) }
    }

    fun onPageSelect(id: String) {
        saved[KEY_SELECTED] = id
    }

    fun onPageAdd(title: String, color: PageColor) {
        viewModelScope.launch { onPageSelect(pageRepository.add(title, color).id) }
    }

    fun onPageEdit(id: String, title: String, color: PageColor) {
        viewModelScope.launch { pageRepository.edit(id, title, color) }
    }

    fun onPagePin(page: Page) {
        // The page moves in the row, but it must stay open.
        onPageSelect(page.id)
        viewModelScope.launch { pageRepository.setPinned(page.id, !page.isPinned) }
    }

    fun onPageMove(page: Page, move: Move) {
        val order = state.value?.pages?.moved(page.id, move) ?: return
        onPageSelect(page.id)
        viewModelScope.launch { pageRepository.reorder(order) }
    }

    fun onPageDelete(id: String) {
        viewModelScope.launch { trashRepository.deletePage(id) }
    }

    fun onPageRestore(id: String) {
        viewModelScope.launch {
            trashRepository.restorePage(id)
            onPageSelect(id)
        }
    }

    fun onCheck(note: Note, offset: Int, isChecked: Boolean) {
        viewModelScope.launch { noteRepository.check(note.id, offset, isChecked) }
    }

    /** A title equal to the default one is not saved, so it keeps following the language. */
    fun onNotebookRename(title: String, defaultTitle: String) =
        titleRepository.setTitle(title.takeIf { it != defaultTitle })
}
