package com.smartearedfox.presentation.pages

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.smartearedfox.R
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.presentation.components.isLowScreen
import com.smartearedfox.presentation.theme.onTabColor
import com.smartearedfox.presentation.theme.tabColor

private const val MAX_TITLE_LENGTH = 100

@get:StringRes
private val PageColor.title: Int
    get() = when (this) {
        PageColor.AMBER -> R.string.color_amber
        PageColor.SAGE -> R.string.color_sage
        PageColor.ORANGE -> R.string.color_orange
        PageColor.LILAC -> R.string.color_lilac
        PageColor.SAND -> R.string.color_sand
    }

/** The name and the color of a new or an existing page. */
@Composable
internal fun PageDialog(
    heading: String,
    title: String,
    color: PageColor,
    onSave: (String, PageColor) -> Unit,
    onDismiss: () -> Unit,
    isLow: Boolean = isLowScreen(),
) {
    var newColor by rememberSaveable { mutableStateOf(color) }
    TitleDialog(heading, title, onSave = { onSave(it, newColor) }, onDismiss = onDismiss, isLow = isLow) {
        FlowRow(Modifier.selectableGroup()) {
            PageColor.entries.forEach { ColorChoice(it, isSelected = it == newColor, onClick = { newColor = it }) }
        }
    }
}

/** What is typed stays after the screen is turned. In a low window the heading is on the field, to leave the height. */
@Composable
internal fun TitleDialog(
    heading: String,
    title: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    isLow: Boolean = isLowScreen(),
    content: @Composable () -> Unit = {},
) {
    var text by rememberSaveable { mutableStateOf(title) }
    val canSave = text.isNotBlank()
    val save = { if (canSave) onSave(text.trim()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(save, enabled = canSave) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = if (isLow) null else ({ Text(heading) }),
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(if (isLow) 8.dp else 16.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(MAX_TITLE_LENGTH) },
                    label = { Text(if (isLow) heading else stringResource(R.string.title)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { save() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                content()
            }
        },
    )
}

@Composable
private fun ColorChoice(color: PageColor, isSelected: Boolean, onClick: () -> Unit) {
    val name = stringResource(color.title)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(CircleShape)
            .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .size(48.dp)
            .padding(6.dp)
            .background(tabColor(color), CircleShape),
    ) {
        if (isSelected) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = onTabColor())
    }
}
