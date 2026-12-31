package com.smartearedfox.presentation.pages

import com.smartearedfox.domain.model.Page

/** What can be done with the open page and with the notebook. */
internal class PagesActions(
    val onSelect: (String) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onEdit: (Page) -> Unit = {},
    val onPin: (Page) -> Unit = {},
    val onMove: (Page, Move) -> Unit = { _, _ -> },
    val onDelete: (Page) -> Unit = {},
    val onRenameNotebook: () -> Unit = {},
)
