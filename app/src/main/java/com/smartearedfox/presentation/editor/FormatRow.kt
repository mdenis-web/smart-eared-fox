package com.smartearedfox.presentation.editor

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.smartearedfox.R

/** Buttons for those who do not know Markdown. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FormatRow(text: TextFieldState, onMicClick: () -> Unit, modifier: Modifier = Modifier) =
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
        FormatButton(R.string.dictate, R.drawable.ic_mic, onClick = onMicClick)
        FormatButton(R.string.undo, R.drawable.ic_undo, isEnabled = text.undoState.canUndo) { text.undoState.undo() }
        FormatButton(R.string.format_checkbox, R.drawable.ic_checkbox) { text.toggleLines(LineMark.CHECKBOX) }
        FormatButton(R.string.format_list, R.drawable.ic_list) { text.toggleLines(LineMark.LIST) }
        FormatButton(R.string.format_bold, R.drawable.ic_bold) { text.toggleAround(BOLD) }
        FormatButton(R.string.format_italic, R.drawable.ic_italic) { text.toggleAround(ITALIC) }
        FormatButton(R.string.format_heading, R.drawable.ic_heading) { text.toggleLines(LineMark.HEADING) }
    }

@Composable
private fun FormatButton(
    @StringRes name: Int,
    @DrawableRes icon: Int,
    isEnabled: Boolean = true,
    onClick: () -> Unit,
) = IconButton(onClick, enabled = isEnabled) { Icon(painterResource(icon), stringResource(name)) }
