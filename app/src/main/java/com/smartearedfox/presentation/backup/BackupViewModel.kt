package com.smartearedfox.presentation.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.RestoredCount
import com.smartearedfox.domain.repository.BackupFile
import com.smartearedfox.domain.repository.BackupFileRepository
import com.smartearedfox.domain.repository.BackupRepository
import com.smartearedfox.domain.usecase.BackupReminder
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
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

sealed interface BackupEvent {
    data class Saved(val noteCount: Int) : BackupEvent

    data object NotSaved : BackupEvent

    data class Restored(val count: RestoredCount) : BackupEvent

    data class NotRestored(val reason: BackupFile) : BackupEvent
}

/** A copy that waits for the word of the user. */
class FoundBackup(val backup: Backup, val count: RestoredCount)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val files: BackupFileRepository,
    private val notebook: BackupRepository,
    private val reminder: BackupReminder,
) : ViewModel() {
    private val mutableFound = MutableStateFlow<FoundBackup?>(null)
    private val mutableEvents = Channel<BackupEvent>(Channel.BUFFERED)
    val lastSavedAt: StateFlow<Instant?> = files.lastSavedAt
    val found: StateFlow<FoundBackup?> = mutableFound.asStateFlow()
    val isReminderShown: StateFlow<Boolean> = reminder.isDue.stateIn(viewModelScope, SharingStarted.Lazily, false)
    val events: Flow<BackupEvent> = mutableEvents.receiveAsFlow()

    fun onLater() = reminder.onLater()

    fun onSave(address: String) {
        viewModelScope.launch {
            val backup = notebook.read()
            val isSaved = files.write(address, backup)
            mutableEvents.send(if (isSaved) BackupEvent.Saved(backup.noteCount) else BackupEvent.NotSaved)
        }
    }

    fun onOpen(address: String) {
        viewModelScope.launch {
            when (val file = files.read(address)) {
                is BackupFile.Ready -> mutableFound.value = FoundBackup(file.backup, notebook.count(file.backup))
                else -> mutableEvents.send(BackupEvent.NotRestored(file))
            }
        }
    }

    fun onDismiss() {
        mutableFound.value = null
    }

    fun onRestore() {
        val backup = found.value?.backup ?: return
        mutableFound.value = null
        viewModelScope.launch { mutableEvents.send(BackupEvent.Restored(notebook.restore(backup))) }
    }
}
