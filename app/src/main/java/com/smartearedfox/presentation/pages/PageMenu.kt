package com.smartearedfox.presentation.pages

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.smartearedfox.R
import com.smartearedfox.domain.model.Page

@Composable
internal fun PageMenu(
    state: PagesState,
    page: Page,
    actions: PagesActions,
    isLow: Boolean,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun Item(@StringRes text: Int, @DrawableRes icon: Int, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(text)) },
        leadingIcon = { Icon(painterResource(icon), contentDescription = null) },
        onClick = {
            isOpen = false
            onClick()
        },
    )
    Box(modifier) {
        IconButton(onClick = { isOpen = true }) {
            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.page_actions))
        }
        DropdownMenu(isOpen, onDismissRequest = { isOpen = false }) {
            Item(R.string.page_edit, R.drawable.ic_edit) { actions.onEdit(page) }
            Item(if (page.isPinned) R.string.page_unpin else R.string.page_pin, R.drawable.ic_pin) {
                actions.onPin(page)
            }
            // Moving with buttons also works for those who cannot drag.
            if (state.pages.moved(page.id, Move.BACK) != null) {
                Item(R.string.page_move_back, R.drawable.ic_back) { actions.onMove(page, Move.BACK) }
            }
            if (state.pages.moved(page.id, Move.FORWARD) != null) {
                Item(R.string.page_move_forward, R.drawable.ic_forward) { actions.onMove(page, Move.FORWARD) }
            }
            if (state.notes.isNotEmpty()) {
                ShareWay.entries.forEach { way -> Item(way.title, way.icon) { actions.onShare(page, way) } }
            }
            Item(R.string.import_file, R.drawable.ic_import, actions.onImport)
            // A low window has no title of the notebook with its button.
            if (isLow) Item(R.string.notebook_rename, R.drawable.ic_edit, actions.onRenameNotebook)
            Item(R.string.page_delete, R.drawable.ic_delete) { actions.onDelete(page) }
        }
    }
}
