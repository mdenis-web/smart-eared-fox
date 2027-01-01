package com.smartearedfox.presentation.backup

import android.content.ActivityNotFoundException
import android.content.res.Resources
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.model.RestoredCount
import com.smartearedfox.domain.repository.BackupFile
import com.smartearedfox.presentation.components.Messages
import com.smartearedfox.presentation.components.Notice
import java.time.Instant
import java.time.LocalDate

private const val ZIP = "application/zip"

/** Some file managers do not know the type of a ZIP. */
private val ANY_FILE = arrayOf("*/*")

internal class BackupState(
    val lastSavedAt: Instant? = null,
    val onSaveClick: () -> Unit = {},
    val onRestoreClick: () -> Unit = {},
    val isReminderShown: Boolean = false,
    val onLater: () -> Unit = {},
)

/** The dialogs and messages of copying are shown over the screen that calls this. */
@Composable
internal fun rememberBackup(messages: Messages, viewModel: BackupViewModel = hiltViewModel()): BackupState {
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ZIP)) { address ->
        address?.let { viewModel.onSave("$it") }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { address ->
        address?.let { viewModel.onOpen("$it") }
    }
    val lastSavedAt by viewModel.lastSavedAt.collectAsStateWithLifecycle()
    val isReminderShown by viewModel.isReminderShown.collectAsStateWithLifecycle()
    val found by viewModel.found.collectAsStateWithLifecycle()
    found?.let { RestoreDialog(it.count, viewModel::onRestore, viewModel::onDismiss) }
    val resources = LocalResources.current
    LaunchedEffect(viewModel, resources) {
        viewModel.events.collect { messages.show(it.text(resources)) }
    }
    val noPicker = stringResource(R.string.import_no_picker)
    fun <T> ActivityResultLauncher<T>.open(input: T) = try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        messages.show(noPicker)
    }
    return BackupState(
        lastSavedAt = lastSavedAt,
        onSaveClick = { create.open("fox-notebook-${LocalDate.now()}.zip") },
        onRestoreClick = { open.open(ANY_FILE) },
        isReminderShown = isReminderShown,
        onLater = viewModel::onLater,
    )
}

@Composable
internal fun BackupReminder(backup: BackupState) = Notice(stringResource(R.string.backup_reminder)) {
    FlowRow {
        TextButton(backup.onLater) { Text(stringResource(R.string.later)) }
        TextButton(backup.onSaveClick) { Text(stringResource(R.string.backup_save)) }
    }
}

@Composable
internal fun RestoreDialog(count: RestoredCount, onRestore: () -> Unit, onDismiss: () -> Unit) {
    val hasNews = count.added + count.updated > 0
    val resources = LocalResources.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.restore_title)) },
        text = {
            Text(
                text = if (hasNews) {
                    "${count.text(resources)}. ${stringResource(R.string.restore_others_stay)}"
                } else {
                    stringResource(R.string.restore_nothing_new)
                },
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(if (hasNews) onRestore else onDismiss) {
                Text(stringResource(if (hasNews) R.string.restore else R.string.done))
            }
        },
        dismissButton = if (hasNews) ({ TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }) else null,
    )
}

/** For example, "Added: 5 notes, updated: 1 note". */
private fun RestoredCount.text(resources: Resources): String {
    fun notes(count: Int) = resources.getQuantityString(R.plurals.note_count, count, count)
    return when {
        updated == 0 -> resources.getString(R.string.restore_added, notes(added))
        added == 0 -> resources.getString(R.string.restore_updated, notes(updated))
        else -> resources.getString(R.string.restore_both, notes(added), notes(updated))
    }
}

private fun BackupEvent.text(resources: Resources): String = when (this) {
    is BackupEvent.Saved -> resources.getQuantityString(R.plurals.backup_saved, noteCount, noteCount)
    BackupEvent.NotSaved -> resources.getString(R.string.backup_failed)
    is BackupEvent.Restored -> count.text(resources)
    is BackupEvent.NotRestored -> reason.text(resources)
}

private fun BackupFile.text(resources: Resources): String = when (this) {
    is BackupFile.Damaged -> resources.getString(R.string.restore_damaged, name)
    BackupFile.NewerVersion -> resources.getString(R.string.restore_newer)
    else -> resources.getString(R.string.restore_not_backup)
}
