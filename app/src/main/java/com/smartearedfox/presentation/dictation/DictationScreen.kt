package com.smartearedfox.presentation.dictation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.presentation.components.Messages
import com.smartearedfox.speech.SpeechProblem

/** Covers the whole app from the tap on the microphone until the text is saved, deleted or put off. */
@Composable
internal fun DictationScreen(step: DictationStep, viewModel: DictationViewModel, modifier: Modifier = Modifier) {
    val firstPage = stringResource(R.string.first_page)
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    when (step) {
        is DictationStep.Listening -> {
            val activity = LocalActivity.current
            // Android does not let a hidden app listen. Turning the phone also stops the screen, but for a moment.
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                if (activity?.isChangingConfigurations != true) step.recording.stop()
            }
            val speech by step.recording.state.collectAsStateWithLifecycle()
            val language by viewModel.language.collectAsStateWithLifecycle()
            val page = pages.find { it.id == step.recording.before.pageId }
            ListeningScreen(
                speech = speech,
                pageTitle = page?.title.orEmpty(),
                language = language,
                actions = ListeningActions(
                    onStop = step.recording::stop,
                    onCancel = { viewModel.onCancel(firstPage) },
                    onLanguageSelect = { viewModel.onLanguageSelect(it, firstPage) },
                ),
                modifier = modifier,
            )
        }

        is DictationStep.Checking -> {
            val actions = CheckingActions(
                onKeep = viewModel::onKeep,
                onClose = viewModel::onClose,
                onSave = { viewModel.onSave(firstPage) },
                onMore = viewModel::onMore,
                onDelete = { viewModel.onDelete(firstPage) },
            )
            CheckingScreen(step.draft, pages, actions, modifier)
        }
    }
}

/** Tells how a dictation ended. */
@Composable
internal fun DictationMessages(
    viewModel: DictationViewModel,
    messages: Messages,
    onRetry: () -> Unit,
    onSaved: (pageId: String) -> Unit,
    onForNote: (DictationEvent.ForNote) -> Unit,
) {
    val resources = LocalResources.current
    val retry by rememberUpdatedState(onRetry)
    val saved by rememberUpdatedState(onSaved)
    val forNote by rememberUpdatedState(onForNote)
    LaunchedEffect(viewModel, resources) {
        val undo = resources.getString(R.string.undo)
        viewModel.events.collect { event ->
            when (event) {
                is DictationEvent.ForNote -> forNote(event)

                is DictationEvent.Saved -> {
                    saved(event.pageId)
                    messages.show(resources.getString(R.string.draft_saved), undo) {
                        viewModel.onNoteDelete(event.noteId)
                    }
                }

                is DictationEvent.Deleted ->
                    messages.show(resources.getString(R.string.draft_deleted), undo) {
                        viewModel.onOpen(event.draft)
                    }

                is DictationEvent.NothingHeard ->
                    messages.show(
                        text = resources.getString(event.problem.text()),
                        action = resources.getString(R.string.retry),
                        onAction = { retry() },
                    )
            }
        }
    }
}

private fun SpeechProblem?.text(): Int = when (this) {
    null -> R.string.nothing_heard
    SpeechProblem.MICROPHONE_BUSY -> R.string.mic_busy
    SpeechProblem.NO_SPACE -> R.string.voice_no_space
    SpeechProblem.NO_MODEL -> R.string.voice_broken
}

/** Asks for the microphone when it is needed for the first time. */
@Composable
internal fun rememberRecordClick(onAllowed: () -> Unit, onDenied: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isAllowed ->
        if (isAllowed) onAllowed() else onDenied()
    }
    return {
        val permission = Manifest.permission.RECORD_AUDIO
        if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            onAllowed()
        } else {
            launcher.launch(permission)
        }
    }
}

@Composable
internal fun MicrophoneDenied(onWrite: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    val app = Uri.fromParts("package", context.packageName, null)
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
                },
            ) { Text(stringResource(R.string.settings_open)) }
        },
        dismissButton = { TextButton(onWrite) { Text(stringResource(R.string.note_write)) } },
        title = { Text(stringResource(R.string.mic_denied)) },
        text = { Text(stringResource(R.string.mic_denied_text), Modifier.verticalScroll(rememberScrollState())) },
    )
}

/** A call, a crash or a closed check has left a dictation behind. */
@Composable
internal fun WaitingDraft(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), color = scheme.surfaceVariant) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.draft_waiting),
                color = scheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onOpen) { Text(stringResource(R.string.open)) }
        }
    }
}
