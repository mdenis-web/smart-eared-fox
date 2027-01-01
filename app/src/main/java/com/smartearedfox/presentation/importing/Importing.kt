package com.smartearedfox.presentation.importing

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.repository.PickedFile
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.Messages

/** File managers often do not know the type of .md files, so all files are offered, and the text is checked later. */
private val ANY_FILE = arrayOf("*/*")
private const val NEW_PAGE = ""

/** Returns what opens the file picker. The rest of the import is shown over the screen that calls this. */
@Composable
internal fun rememberImport(
    messages: Messages,
    onAdded: (pageId: String) -> Unit,
    viewModel: ImportViewModel = hiltViewModel(),
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { address ->
        address?.let { viewModel.onFile("$it") }
    }
    val file by viewModel.file.collectAsStateWithLifecycle()
    val pages by viewModel.pages.collectAsStateWithLifecycle()
    file?.let { ImportDialog(it, pages, viewModel::onPageSelect, viewModel::onDismiss) }
    ImportMessages(viewModel, messages, onAdded)
    val noPicker = stringResource(R.string.import_no_picker)
    return {
        try {
            launcher.launch(ANY_FILE)
        } catch (_: ActivityNotFoundException) {
            messages.show(noPicker)
        }
    }
}

@Composable
internal fun ImportDialog(
    file: ImportedFile,
    pages: List<Page>,
    onPageSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) = ChoiceDialog(
    title = stringResource(R.string.import_where),
    options = listOf(NEW_PAGE to stringResource(R.string.import_new_page, file.title)) + pages.map {
        it.id to it.title
    },
    selected = null,
    onSelect = { id -> onPageSelect(id.takeIf { it != NEW_PAGE }) },
    onDismiss = onDismiss,
)

@Composable
private fun ImportMessages(viewModel: ImportViewModel, messages: Messages, onAdded: (String) -> Unit) {
    val resources = LocalResources.current
    val added by rememberUpdatedState(onAdded)
    LaunchedEffect(viewModel, resources) {
        viewModel.events.collect { event ->
            when (event) {
                is ImportEvent.Failed -> messages.show(resources.getString(event.reason.text()))

                is ImportEvent.Added -> {
                    added(event.pageId)
                    messages.show(
                        text = resources.getQuantityString(R.plurals.import_added, event.count, event.count),
                        action = resources.getString(R.string.undo),
                        onAction = { viewModel.onUndo(event) },
                    )
                }
            }
        }
    }
}

@StringRes
private fun PickedFile.text(): Int = when (this) {
    PickedFile.TooLarge -> R.string.import_too_large
    PickedFile.NotText -> R.string.import_not_text
    else -> R.string.import_unreadable
}
