package com.smartearedfox.presentation.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.Messages
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.theme.tabColor

private enum class PagesDialog { ADD, EDIT, RENAME_NOTEBOOK }

@Composable
fun PagesScreen(
    contentPadding: PaddingValues,
    messages: Messages,
    onNoteAdd: (Page) -> Unit,
    onNoteOpen: (Note, Page) -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PagesViewModel = hiltViewModel(),
    noteViewModel: NoteViewModel = hiltViewModel(),
    notice: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val defaultTitle = stringResource(R.string.notebook_title)
    val notebookTitle = viewModel.notebookTitle.collectAsStateWithLifecycle().value ?: defaultTitle
    val firstPageTitle = stringResource(R.string.first_page)
    val deleted = stringResource(R.string.page_deleted)
    val undo = stringResource(R.string.undo)
    var dialog by rememberSaveable { mutableStateOf<PagesDialog?>(null) }
    var chosenNote by rememberSaveable { mutableStateOf<String?>(null) }
    val sharing = rememberSharing(messages, noteViewModel)
    LaunchedEffect(Unit) { viewModel.onOpen(firstPageTitle) }
    val actions = PagesActions(
        onSelect = viewModel::onPageSelect,
        onAdd = { dialog = PagesDialog.ADD },
        onEdit = { dialog = PagesDialog.EDIT },
        onPin = viewModel::onPagePin,
        onMove = viewModel::onPageMove,
        onDelete = { page ->
            viewModel.onPageDelete(page.id)
            messages.show(deleted, undo, onAction = { viewModel.onPageRestore(page.id) })
        },
        onShare = { page, way -> sharing.share(page, state?.notes.orEmpty(), way) },
        onImport = onImport,
        onNoteAdd = onNoteAdd,
        onNoteClick = { chosenNote = it.id },
        onCheck = noteViewModel::onCheck,
        onRenameNotebook = { dialog = PagesDialog.RENAME_NOTEBOOK },
    )
    // Nothing is shown while the pages are read: a short "no notes" would frighten.
    val shown = state ?: return
    PagesContent(shown, notebookTitle, actions, contentPadding, modifier, notice = notice)
    dialog?.let { open ->
        OpenedDialog(open, shown, notebookTitle, viewModel, defaultTitle, onClose = { dialog = null })
    }
    shown.notes.find { it.id == chosenNote }?.let { note ->
        ChosenNote(note, shown, messages, noteViewModel, onNoteOpen, onClose = { chosenNote = null })
    }
}

/** The menu of a note, and then the choice of a page for it. */
@Composable
private fun ChosenNote(
    note: Note,
    state: PagesState,
    messages: Messages,
    viewModel: NoteViewModel,
    onOpen: (Note, Page) -> Unit,
    onClose: () -> Unit,
) {
    val sharing = rememberSharing(messages, viewModel)
    var isMoving by rememberSaveable { mutableStateOf(false) }
    val undo = stringResource(R.string.undo)
    val deleted = stringResource(R.string.note_deleted)
    val moved = stringResource(R.string.note_moved)
    val otherPages = state.pages.filter { it.id != note.pageId }
    if (isMoving) {
        ChoiceDialog(
            title = stringResource(R.string.note_move),
            options = otherPages.map { it.id to it.title },
            selected = null,
            onSelect = { pageId ->
                onClose()
                viewModel.onMove(note, pageId)
                messages.show(moved, undo, onAction = { viewModel.onMove(note, note.pageId) })
            },
            onDismiss = onClose,
        )
        return
    }
    val actions = NoteMenuActions(
        onEdit = {
            onClose()
            state.selected?.let { onOpen(note, it) }
        },
        onShare = { way ->
            onClose()
            sharing.share(note, way)
        },
        onMove = { isMoving = true }.takeIf { otherPages.isNotEmpty() },
        onDelete = {
            onClose()
            viewModel.onDelete(note)
            messages.show(deleted, undo, onAction = { viewModel.onRestore(note) })
        },
    )
    NoteMenu(note, actions, onDismiss = onClose)
}

@Composable
private fun OpenedDialog(
    dialog: PagesDialog,
    state: PagesState,
    notebookTitle: String,
    viewModel: PagesViewModel,
    defaultTitle: String,
    onClose: () -> Unit,
) = when (dialog) {
    PagesDialog.ADD -> PageDialog(
        heading = stringResource(R.string.page_add),
        title = "",
        color = PageColor.entries[state.pages.size % PageColor.entries.size],
        onSave = { title, color ->
            viewModel.onPageAdd(title, color)
            onClose()
        },
        onDismiss = onClose,
    )

    PagesDialog.EDIT -> state.selected?.let { page ->
        PageDialog(
            heading = stringResource(R.string.page_edit),
            title = page.title,
            color = page.color,
            onSave = { title, color ->
                viewModel.onPageEdit(page.id, title, color)
                onClose()
            },
            onDismiss = onClose,
        )
    }

    PagesDialog.RENAME_NOTEBOOK -> TitleDialog(
        heading = stringResource(R.string.notebook_rename),
        title = notebookTitle,
        onSave = {
            viewModel.onNotebookRename(it, defaultTitle)
            onClose()
        },
        onDismiss = onClose,
    )
}

@Composable
internal fun PagesContent(
    state: PagesState,
    notebookTitle: String,
    actions: PagesActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
    notice: @Composable () -> Unit = {},
) {
    val direction = LocalLayoutDirection.current
    val sides = PaddingValues(
        start = contentPadding.calculateStartPadding(direction),
        end = contentPadding.calculateEndPadding(direction),
    )
    val feeds = rememberSaveableStateHolder()
    Column(modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        if (!isLow) {
            NotebookTitle(notebookTitle, actions.onRenameNotebook, Modifier.padding(sides))
        }
        PageTabs(state.pages, state.selected, actions.onSelect, actions.onAdd, sides)
        Box(Modifier.padding(sides)) { notice() }
        state.selected?.let { page ->
            HorizontalDivider(thickness = 3.dp, color = tabColor(page.color))
            // Every page keeps its place in the list.
            feeds.SaveableStateProvider(page.id) {
                NoteFeed(
                    page = page,
                    notes = state.notes,
                    actions = actions,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(sides),
                    menu = { PageMenu(state, page, actions, isLow) },
                )
            }
        }
    }
}

@Composable
private fun NotebookTitle(title: String, onRename: () -> Unit, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(start = 20.dp, end = 4.dp)) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f, fill = false).semantics { heading() },
        )
        IconButton(onRename) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.notebook_rename),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
