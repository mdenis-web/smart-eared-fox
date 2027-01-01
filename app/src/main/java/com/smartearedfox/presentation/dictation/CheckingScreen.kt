package com.smartearedfox.presentation.dictation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.smartearedfox.R
import com.smartearedfox.domain.model.Page
import com.smartearedfox.parser.Removed
import com.smartearedfox.presentation.components.ChoiceDialog
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.screenEdges
import com.smartearedfox.presentation.components.tabMovesFocus
import com.smartearedfox.presentation.theme.tabColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop

private val MAX_WIDTH = 720.dp
private const val SAVE_EVERY_MS = 1_000L

internal class CheckingActions(
    /** Saves the changes, but not the note. */
    val onKeep: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onDelete: () -> Unit = {},
)

/** What the fox has heard. It becomes a note only after "save". */
@Composable
internal fun CheckingScreen(
    draft: OpenedDraft,
    pages: List<Page>,
    actions: CheckingActions,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
) {
    val keep = rememberUpdatedState(actions.onKeep)
    LaunchedEffect(draft) {
        snapshotFlow { Triple(draft.pageId, draft.title.text, draft.body.text) }.drop(1).conflate().collect {
            keep.value()
            delay(SAVE_EVERY_MS)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { actions.onKeep() }
    BackHandler(onBack = actions.onClose)
    Surface(modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.windowInsetsPadding(WindowInsets.screenEdges.union(WindowInsets.ime)),
        ) {
            Heading(actions.onClose)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = MAX_WIDTH)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                PageField(draft, pages)
                TextField(draft.title, stringResource(R.string.draft_title), TextFieldLineLimits.SingleLine)
                TextField(draft.body, stringResource(R.string.note_body))
                draft.removed?.let { RemovedWords(it, draft::bringBack) }
                // With the keyboard a low window has no place for buttons under the text.
                if (isLow) Buttons(draft, actions)
            }
            if (!isLow) Buttons(draft, actions, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
    }
}

@Composable
private fun Heading(onClose: () -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        IconButton(onClose) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) }
        Text(
            text = stringResource(R.string.draft_check),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
    }

@Composable
private fun PageField(draft: OpenedDraft, pages: List<Page>) {
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val page = pages.find { it.id == draft.pageId }
    // An empty notebook gets its first page together with the note.
    if (pages.isEmpty()) return
    OutlinedButton(
        onClick = { isChoosing = true },
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        if (page != null) Box(Modifier.size(16.dp).background(tabColor(page.color), CircleShape))
        Text(
            text = stringResource(R.string.page) + ": " + (page?.title ?: stringResource(R.string.draft_page_choose)),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Icon(painterResource(R.drawable.ic_down), contentDescription = null)
    }
    if (isChoosing) {
        ChoiceDialog(
            title = stringResource(R.string.draft_page_choose),
            options = pages.map { it.id to it.title },
            selected = draft.pageId,
            onSelect = {
                draft.pageId = it
                isChoosing = false
            },
            onDismiss = { isChoosing = false },
        )
    }
}

@Composable
private fun TextField(
    state: TextFieldState,
    label: String,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
) = OutlinedTextField(
    state = state,
    label = { Text(label) },
    lineLimits = lineLimits,
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    modifier = Modifier.fillMaxWidth().tabMovesFocus(),
)

@Composable
private fun RemovedWords(removed: Removed, onBringBack: () -> Unit) {
    val words = (removed.fillers.distinct() + listOfNotNull(removed.command)).map { "«$it»" }
    val repeats = pluralStringResource(R.plurals.draft_repeats, removed.repeats, removed.repeats)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(
                R.string.draft_removed,
                (words + listOfNotNull(repeats.takeIf { removed.repeats > 0 })).joinToString(),
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onBringBack) { Text(stringResource(R.string.draft_bring_back)) }
    }
}

@Composable
private fun Buttons(draft: OpenedDraft, actions: CheckingActions, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.widthIn(max = MAX_WIDTH).fillMaxWidth()) {
        Button(
            onClick = actions.onSave,
            enabled = draft.title.text.isNotBlank() || draft.body.text.isNotBlank(),
            colors = ButtonDefaults.buttonColors(scheme.primaryContainer, scheme.onPrimaryContainer),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(stringResource(R.string.draft_save), style = MaterialTheme.typography.bodyLarge) }
        FlowRow(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(actions.onMore) {
                Icon(painterResource(R.drawable.ic_mic), contentDescription = null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.draft_more))
            }
            TextButton(actions.onDelete, colors = ButtonDefaults.textButtonColors(contentColor = scheme.error)) {
                Text(stringResource(R.string.draft_delete))
            }
        }
    }
}
