package com.smartearedfox.presentation.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.smartearedfox.R
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.presentation.markdown.MarkdownText
import com.smartearedfox.presentation.theme.tabColor
import java.time.LocalDate

/** Longer lines are hard to read on a tablet. */
private val MAX_WIDTH = 720.dp
private val LINE = 3.dp

@Composable
internal fun NoteFeed(
    page: Page,
    notes: List<Note>,
    actions: PagesActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit = {},
) {
    // The app may stay in memory for days, and "today" must not become a lie.
    var today by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        today = LocalDate.now()
        onPauseOrDispose {}
    }
    LazyColumn(
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        item(key = "header") { FeedHeader(page.title, notes.size, onNoteAdd = { actions.onNoteAdd(page) }, menu) }
        if (notes.isEmpty()) {
            item(key = "empty") { EmptyPage(onNoteAdd = { actions.onNoteAdd(page) }) }
        }
        items(notes, key = Note::id) { note -> NoteItem(note, page, today, actions) }
    }
}

@Composable
private fun FeedHeader(title: String, noteCount: Int, onNoteAdd: () -> Unit, menu: @Composable () -> Unit) {
    Row(
        Modifier.widthIn(max = MAX_WIDTH).fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
    ) {
        Column(Modifier.weight(1f).padding(top = 8.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            if (noteCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.note_count, noteCount, noteCount),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        IconButton(onNoteAdd) { Icon(painterResource(R.drawable.ic_note_add), stringResource(R.string.note_add)) }
        menu()
    }
}

@Composable
private fun EmptyPage(onNoteAdd: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(24.dp),
    ) {
        Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.height(120.dp))
        Text(
            text = stringResource(R.string.page_empty),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        TextButton(onNoteAdd) { Text(stringResource(R.string.note_write)) }
    }
}

@Composable
private fun NoteItem(note: Note, page: Page, today: LocalDate, actions: PagesActions) {
    val line = tabColor(page.color)
    Column(
        Modifier
            .widthIn(max = MAX_WIDTH)
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.note_edit)) { actions.onNoteOpen(note, page) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .drawBehind {
                val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - LINE.toPx()
                drawRect(line, Offset(x, 0f), Size(LINE.toPx(), size.height))
            }
            .padding(start = 15.dp, top = 2.dp, bottom = 2.dp),
    ) {
        if (note.title.isNotBlank()) {
            Text(note.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            text = noteDate(note.createdAt, today),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        MarkdownText(note.body, onCheck = { offset, isChecked -> actions.onCheck(note, offset, isChecked) })
    }
}
