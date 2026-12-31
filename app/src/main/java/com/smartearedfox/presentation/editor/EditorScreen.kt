package com.smartearedfox.presentation.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.smartearedfox.R
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.components.screenEdges
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop

private const val SAVE_EVERY_MS = 1_000L
private val MAX_WIDTH = 720.dp

/** Has no "cancel": the text is saved while it is written, and "done" only closes the editor. */
@Composable
internal fun EditorScreen(
    note: OpenedNote,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isLow: Boolean = isLowScreen(),
) {
    val save = rememberUpdatedState(onSave)
    LaunchedEffect(note) {
        snapshotFlow { note.title.text to note.body.text }.drop(1).conflate().collect {
            save.value()
            delay(SAVE_EVERY_MS)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onSave() }
    BackHandler(onBack = onClose)
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.screenEdges.union(WindowInsets.ime))) {
            // In a low window the keyboard leaves place only for one row of buttons.
            TopRow(onClose) {
                if (isLow) {
                    FormatRow(note.body, Modifier.weight(1f))
                } else {
                    Text(
                        text = note.pageTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            HorizontalDivider()
            Fields(note, Modifier.weight(1f).align(Alignment.CenterHorizontally))
            if (!isLow) {
                HorizontalDivider()
                FormatRow(note.body, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TopRow(onClose: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        IconButton(onClose) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        content()
        TextButton(onClose) { Text(stringResource(R.string.done)) }
    }

@Composable
private fun Fields(note: OpenedNote, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(note) { focus.requestFocus() }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .widthIn(max = MAX_WIDTH)
            .fillMaxSize()
            // The empty place under a short text belongs to it.
            .pointerInput(note) { detectTapGestures { focus.requestFocus() } }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Field(
            state = note.title,
            label = stringResource(R.string.note_title),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            lineLimits = TextFieldLineLimits.SingleLine,
        )
        Field(
            state = note.body,
            label = stringResource(R.string.note_body),
            style = MaterialTheme.typography.bodyLarge,
            input = ContinueList,
            modifier = Modifier.focusRequester(focus),
        )
    }
}

@Composable
private fun Field(
    state: TextFieldState,
    label: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    input: InputTransformation? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
) {
    val scheme = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val isSingleLine = lineLimits == TextFieldLineLimits.SingleLine
    BasicTextField(
        state = state,
        inputTransformation = input,
        textStyle = style.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        lineLimits = lineLimits,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = if (isSingleLine) ImeAction.Next else ImeAction.Default,
        ),
        decorator = { field ->
            Box {
                if (state.text.isEmpty()) Text(label, color = scheme.onSurfaceVariant, style = style)
                field()
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            // Without this Tab writes a tab, and there is no way out of the field from a keyboard.
            .onPreviewKeyEvent { event ->
                val isTab = event.key == Key.Tab
                if (isTab && event.type == KeyEventType.KeyDown) {
                    focusManager.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
                }
                isTab
            },
    )
}
