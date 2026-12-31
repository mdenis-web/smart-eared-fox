package com.smartearedfox.presentation.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_DELAY_MS = 5_000L

/** @property pages those that are not deleted. */
data class TrashState(val trash: Trash, val pages: List<Page>)

@HiltViewModel
class TrashViewModel @Inject constructor(private val trash: TrashRepository, pages: PageRepository) : ViewModel() {
    /** Null until the trash is read. */
    val state: StateFlow<TrashState?> = combine(trash.trash, pages.pages, ::TrashState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_DELAY_MS), null)

    fun onPageRestore(id: String) {
        viewModelScope.launch { trash.restorePage(id) }
    }

    fun onNoteRestore(id: String, toPageId: String) {
        viewModelScope.launch { trash.restoreNote(id, toPageId) }
    }
}
