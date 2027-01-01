package com.smartearedfox.presentation.report

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.presentation.about.Document
import com.smartearedfox.presentation.about.DocumentScreen
import com.smartearedfox.presentation.components.CONTACT_EMAIL
import com.smartearedfox.presentation.components.textWithLinks
import com.smartearedfox.presentation.components.writeEmail

/** After a crash the next start asks once whether to send a report. */
@Composable
internal fun CrashOffer(viewModel: ReportViewModel = hiltViewModel()) {
    val isOffered by viewModel.isOffered.collectAsStateWithLifecycle()
    var isWriting by rememberSaveable { mutableStateOf(false) }
    var document by rememberSaveable { mutableStateOf<Document?>(null) }
    val opened = document
    LaunchedEffect(Unit) { viewModel.checkCrashes() }
    when {
        // The dialog about the letter returns after the policy.
        opened != null -> DocumentScreen(opened, onOpen = { document = it }, onClose = { document = null })

        isWriting -> WriteLetter(
            letter = Letter.REPORT,
            onPolicy = { document = Document.PRIVACY },
            onClose = { isWriting = false },
            viewModel = viewModel,
        )

        isOffered -> CrashDialog(
            onSend = {
                isWriting = true
                viewModel.onOfferClose()
            },
            onDismiss = viewModel::onOfferClose,
        )
    }
}

@Composable
internal fun CrashDialog(onSend: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onSend) { Text(stringResource(R.string.about_report)) } },
    dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.crash_later)) } },
    title = { Text(stringResource(R.string.crash_title)) },
    text = { Text(stringResource(R.string.crash_text), Modifier.verticalScroll(rememberScrollState())) },
)

/** Asks for the consent and opens a draft in the mail app, or shows its text when there is none. */
@Composable
internal fun WriteLetter(
    letter: Letter,
    onPolicy: () -> Unit,
    onClose: () -> Unit,
    viewModel: ReportViewModel = hiltViewModel(),
) {
    var isAgreed by rememberSaveable { mutableStateOf(false) }
    var unsent by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val resources = LocalResources.current
    if (!isAgreed) {
        ConsentDialog(onAgree = { isAgreed = true }, onPolicy = onPolicy, onDismiss = onClose)
        return
    }
    val isReport = letter == Letter.REPORT
    val onTaken = {
        if (isReport) viewModel.onReportTaken()
        onClose()
    }
    LaunchedEffect(Unit) {
        if (unsent != null) return@LaunchedEffect
        val text = if (isReport) resources.errorReport(viewModel.lastCrashes()) else ""
        val body = text + resources.getString(R.string.consent_mark)
        val subject = resources.getString(if (isReport) R.string.report_subject else R.string.app_name)
        if (context.writeEmail(subject, body)) onTaken() else unsent = body.trim()
    }
    unsent?.let { text ->
        LetterTextDialog(
            text = text,
            onCopy = {
                context.copy("$CONTACT_EMAIL\n\n$text")
                onTaken()
            },
            onDismiss = onClose,
        )
    }
}

private fun Context.copy(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text))

@Composable
internal fun ConsentDialog(onAgree: () -> Unit, onPolicy: () -> Unit, onDismiss: () -> Unit) {
    val policy = mapOf(stringResource(R.string.privacy_title) to onPolicy)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onAgree) { Text(stringResource(R.string.consent_agree)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.consent_title)) },
        text = {
            Text(
                text = textWithLinks(stringResource(R.string.consent_text, CONTACT_EMAIL), policy),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
    )
}

/** For a phone without a mail app: the text can be sent in any other way. */
@Composable
internal fun LetterTextDialog(text: String, onCopy: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onCopy) { Text(stringResource(R.string.copy)) } },
    dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    title = { Text(stringResource(R.string.no_mail_title)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.no_mail_text, CONTACT_EMAIL))
            SelectionContainer { Text(text, style = MaterialTheme.typography.bodySmall) }
        }
    },
)
