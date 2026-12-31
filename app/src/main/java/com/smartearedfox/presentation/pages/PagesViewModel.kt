package com.smartearedfox.presentation.pages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.PageRepository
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

@HiltViewModel
class PagesViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val pageRepository: PageRepository,
    noteRepository: NoteRepository,
) : ViewModel() {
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
}
