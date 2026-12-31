package com.smartearedfox.presentation.pages

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.domain.model.Note
import com.smartearedfox.presentation.markdown.readMarkdown

/** The title of the note, or its first words if there is none. */
internal fun Note.name(): String =
    title.ifBlank { readMarkdown(body).firstOrNull { it.text.isNotBlank() }?.text?.text.orEmpty() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteMenu(note: Note, actions: NoteMenuActions, onDismiss: () -> Unit) {
    // Half of the list would hide actions in a low window.
    val state =
        rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    ModalBottomSheet(onDismiss, sheetState = state) {
        NoteMenuContent(note, actions)
    }
}

@Composable
internal fun NoteMenuContent(note: Note, actions: NoteMenuActions, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        Text(
            text = note.name(),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).semantics { heading() },
        )
        MenuRow(R.string.note_edit, R.drawable.ic_edit, actions.onEdit)
        ShareWay.entries.forEach { way -> MenuRow(way.title, way.icon, onClick = { actions.onShare(way) }) }
        actions.onMove?.let { MenuRow(R.string.note_move, R.drawable.ic_forward, it) }
        MenuRow(R.string.note_delete, R.drawable.ic_delete, actions.onDelete, MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun MenuRow(
    @StringRes text: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface,
) = Row(
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 48.dp)
        .padding(horizontal = 24.dp, vertical = 8.dp),
) {
    Icon(painterResource(icon), contentDescription = null, tint = color)
    Text(stringResource(text), color = color, style = MaterialTheme.typography.bodyLarge)
}
