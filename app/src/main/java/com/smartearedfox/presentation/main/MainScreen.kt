package com.smartearedfox.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartearedfox.R
import com.smartearedfox.domain.model.Page
import com.smartearedfox.presentation.about.AboutScreen
import com.smartearedfox.presentation.backup.BackupReminder
import com.smartearedfox.presentation.backup.BackupState
import com.smartearedfox.presentation.backup.rememberBackup
import com.smartearedfox.presentation.components.Messages
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.rememberMessages
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.dictation.DictationMessages
import com.smartearedfox.presentation.dictation.DictationScreen
import com.smartearedfox.presentation.dictation.DictationViewModel
import com.smartearedfox.presentation.dictation.MicrophoneDenied
import com.smartearedfox.presentation.dictation.WaitingDraft
import com.smartearedfox.presentation.dictation.rememberRecordClick
import com.smartearedfox.presentation.editor.EditorScreen
import com.smartearedfox.presentation.editor.EditorViewModel
import com.smartearedfox.presentation.editor.OpenedNote
import com.smartearedfox.presentation.importing.rememberImport
import com.smartearedfox.presentation.pages.PagesScreen
import com.smartearedfox.presentation.pages.PagesViewModel
import com.smartearedfox.presentation.settings.SettingsScreen
import com.smartearedfox.presentation.trash.TrashScreen

/** What the settings open over the tabs. */
private enum class Over { TRASH, ABOUT }

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    editor: EditorViewModel = hiltViewModel(),
    dictation: DictationViewModel = hiltViewModel(),
    pages: PagesViewModel = hiltViewModel(),
) {
    var tab by rememberSaveable { mutableStateOf(Tab.PAGES) }
    val messages = rememberMessages()
    var over by rememberSaveable { mutableStateOf<Over?>(null) }
    var isMicrophoneDenied by rememberSaveable { mutableStateOf(false) }
    val screens = rememberSaveableStateHolder()
    val pageState by pages.state.collectAsStateWithLifecycle()
    val step by dictation.step.collectAsStateWithLifecycle()
    val note by editor.opened.collectAsStateWithLifecycle()
    val record = rememberRecordClick(
        onAllowed = { dictation.onRecord(note?.pageId ?: pageState?.selected?.id, isForNote = note != null) },
        onDenied = { isMicrophoneDenied = true },
    )
    val showPage = { pageId: String -> pages.onPageSelect(pageId).also { tab = Tab.PAGES } }
    val backup = rememberBackup(messages)
    val importFile = rememberImport(messages, onAdded = showPage)
    DictationMessages(
        viewModel = dictation,
        messages = messages,
        onRetry = record,
        onSaved = showPage,
        onForNote = { editor.onDictated(it.draft, it.words) },
    )
    if (isMicrophoneDenied) {
        val page = pageState?.selected.takeIf { note == null }
        Denied(page, editor, onClose = { isMicrophoneDenied = false })
    }
    step?.let { DictationScreen(it, dictation, modifier) }
        ?: note?.let { OpenedNoteScreen(it, editor, messages, record, modifier) }
        ?: over?.let { OverScreen(it, onClose = { over = null }, modifier) }
        ?: run {
            BackHandler(enabled = tab != Tab.PAGES) { tab = Tab.PAGES }
            MainLayout(
                selected = tab,
                onSelect = { tab = it },
                onMicClick = record,
                modifier = modifier,
                snackbar = messages.host,
            ) { padding ->
                // Every tab keeps its place in the list.
                screens.SaveableStateProvider(tab.name) {
                    when (tab) {
                        Tab.PAGES -> PagesScreen(
                            contentPadding = padding,
                            messages = messages,
                            onNoteAdd = editor::onNew,
                            onNoteOpen = editor::onOpen,
                            onImport = importFile,
                            viewModel = pages,
                            notice = { Notices(dictation, backup) },
                        )

                        Tab.SETTINGS -> SettingsScreen(importFile, {
                            over = Over.TRASH
                        }, { over = Over.ABOUT }, backup, padding)
                    }
                }
            }
        }
}

@Composable
private fun OverScreen(over: Over, onClose: () -> Unit, modifier: Modifier = Modifier) = when (over) {
    Over.TRASH -> TrashScreen(onClose, modifier)
    Over.ABOUT -> AboutScreen(onClose, modifier)
}

@Composable
private fun OpenedNoteScreen(
    note: OpenedNote,
    editor: EditorViewModel,
    messages: Messages,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val noteDeleted = stringResource(R.string.empty_note_deleted)
    val undo = stringResource(R.string.undo)
    val onClose = {
        editor.onClose { id ->
            messages.show(noteDeleted, undo, onAction = { editor.onRestore(id, note.pageId) })
        }
    }
    EditorScreen(note, editor::onSave, onClose, onMicClick, modifier, snackbar = messages.host)
}

@Composable
private fun Notices(dictation: DictationViewModel, backup: BackupState) {
    val draft by dictation.waiting.collectAsStateWithLifecycle()
    draft?.let { WaitingDraft(onOpen = { dictation.onOpen(it) }) }
        ?: if (backup.isReminderShown) BackupReminder(backup) else Unit
}

/** [page] gets a new note if the user chooses to write. It is null if a note is already open. */
@Composable
private fun Denied(page: Page?, editor: EditorViewModel, onClose: () -> Unit) = MicrophoneDenied(
    onWrite = {
        onClose()
        page?.let(editor::onNew)
    },
    onDismiss = onClose,
)

/** The content gets the padding that keeps it clear of the bar, and may scroll under it. */
@Composable
internal fun MainLayout(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable (PaddingValues) -> Unit,
) {
    val edges = WindowInsets.screenEdges
    val besideBar = if (isLow) {
        Modifier.windowInsetsPadding(edges.only(WindowInsetsSides.Start)).padding(start = sideBarThickness())
    } else {
        Modifier
    }
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box {
            Scaffold(
                modifier = besideBar,
                bottomBar = { if (!isLow) BottomFoxBar(selected, onSelect, onMicClick) },
                snackbarHost = { SnackbarHost(snackbar) },
                contentWindowInsets = edges,
            ) { padding -> content(if (isLow) padding.clearOfRing() else padding) }
            if (isLow) SideFoxBar(selected, onSelect, onMicClick)
        }
    }
}

/** The ring around the microphone stands out of the side bar over the content. */
@Composable
private fun PaddingValues.clearOfRing(): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction) + BUMP,
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding(),
    )
}
