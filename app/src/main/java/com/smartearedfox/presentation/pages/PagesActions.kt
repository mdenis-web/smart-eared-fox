package com.smartearedfox.presentation.pages

import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page

/** What can be done with the open page and with the notebook. */
internal class PagesActions(
    val onSelect: (String) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onEdit: (Page) -> Unit = {},
    val onPin: (Page) -> Unit = {},
    val onMove: (Page, Move) -> Unit = { _, _ -> },
    val onDelete: (Page) -> Unit = {},
    val onShare: (Page, ShareWay) -> Unit = { _, _ -> },
    val onImport: () -> Unit = {},
    val onNoteAdd: (Page) -> Unit = {},
    val onNoteClick: (Note) -> Unit = {},
    /** Gets the note, the place of the checkbox in its text and the new state. */
    val onCheck: (Note, Int, Boolean) -> Unit = { _, _, _ -> },
    val onRenameNotebook: () -> Unit = {},
)

/** What can be done with a note. */
internal class NoteMenuActions(
    val onEdit: () -> Unit = {},
    val onShare: (ShareWay) -> Unit = {},
    /** Null when there is no other page. */
    val onMove: (() -> Unit)? = null,
    val onDelete: () -> Unit = {},
)
