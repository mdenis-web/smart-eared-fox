package com.smartearedfox.presentation.trash

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.usecase.TRASH_DAYS
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.pages.name
import com.smartearedfox.presentation.pages.noteDate
import java.time.Instant
import java.time.LocalDate

private val MAX_WIDTH = 640.dp

@Composable
fun TrashScreen(onClose: () -> Unit, modifier: Modifier = Modifier, viewModel: TrashViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onClose)
    TrashContent(state, onClose, viewModel::onPageRestore, viewModel::onNoteRestore, modifier)
}

@Composable
internal fun TrashContent(
    state: TrashState?,
    onClose: () -> Unit,
    onPageRestore: (String) -> Unit,
    onNoteRestore: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A note that waits for a new page, because its own is deleted too.
    var homeless by rememberSaveable { mutableStateOf<String?>(null) }
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.screenEdges)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                IconButton(onClose) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                Text(
                    text = stringResource(R.string.trash),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }
            state?.let {
                TrashList(it, onPageRestore, onNoteRestore = { id, pageId ->
                    if (it.pages.any { page -> page.id == pageId }) onNoteRestore(id, pageId) else homeless = id
                })
            }
        }
    }
    homeless?.let { id ->
        PageChoice(state, onDismiss = { homeless = null }) { pageId ->
            homeless = null
            onNoteRestore(id, pageId)
        }
    }
}

@Composable
private fun PageChoice(state: TrashState?, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val pages = state?.pages ?: return
    if (pages.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.done)) } },
            text = { Text(stringResource(R.string.trash_no_pages)) },
        )
    } else {
        ChoiceDialog(
            title = stringResource(R.string.trash_choose_page),
            options = pages.map { it.id to it.title },
            selected = null,
            onSelect = onSelect,
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun TrashList(state: TrashState, onPageRestore: (String) -> Unit, onNoteRestore: (String, String) -> Unit) {
    val (pages, notes) = state.trash
    val pageText = stringResource(R.string.page)
    val noteText = stringResource(R.string.note)
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "about") {
            val isEmpty = pages.isEmpty() && notes.isEmpty()
            Text(
                text = if (isEmpty) {
                    stringResource(R.string.trash_empty)
                } else {
                    pluralStringResource(R.plurals.trash_kept, TRASH_DAYS, TRASH_DAYS)
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        items(pages, key = { "page ${it.item.id}" }) { (page, deletedAt) ->
            TrashRow(page.title, pageText, deletedAt, onRestore = { onPageRestore(page.id) })
        }
        items(notes, key = { "note ${it.item.id}" }) { (note, deletedAt) ->
            TrashRow(note.name(), noteText, deletedAt, onRestore = { onNoteRestore(note.id, note.pageId) })
        }
    }
}

@Composable
private fun TrashRow(name: String, kind: String, deletedAt: Instant, onRestore: () -> Unit) {
    val description = stringResource(R.string.trash_restore_name, name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .widthIn(max = MAX_WIDTH)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 20.dp, top = 4.dp, end = 8.dp, bottom = 4.dp),
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.trash_deleted_at, kind, noteDate(deletedAt, LocalDate.now())),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TextButton(onRestore, Modifier.semantics { contentDescription = description }) {
            Text(stringResource(R.string.trash_restore))
        }
    }
}
