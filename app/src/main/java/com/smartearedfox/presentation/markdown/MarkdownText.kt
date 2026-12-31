package com.smartearedfox.presentation.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.smartearedfox.presentation.markdown.MarkdownBlock.Type

private val INDENT = 20.dp

/** Deeper lists stay at this level, or a narrow screen has no place for the text. */
private const val MAX_INDENT = 4

/** @param onCheck gets the place of the checkbox in [source] and its new state. */
@Composable
internal fun MarkdownText(source: String, onCheck: (Int, Boolean) -> Unit, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    val blocks = remember(source, linkColor) {
        val style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
        readMarkdown(source, TextLinkStyles(style))
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = modifier) {
        blocks.forEach { block ->
            val inset = Modifier.padding(start = INDENT * block.indent.coerceAtMost(MAX_INDENT))
            when {
                block.checkbox != null -> CheckboxLine(block, block.checkbox, onCheck, inset)
                block.marker != null -> ListLine(block, block.marker, inset)
                block.type == Type.LINE -> HorizontalDivider(inset.padding(vertical = 8.dp))
                else -> BlockText(block, inset)
            }
        }
    }
}

@Composable
private fun CheckboxLine(
    block: MarkdownBlock,
    checkbox: MarkdownBlock.Checkbox,
    onCheck: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) = Row(
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier
        .fillMaxWidth()
        .toggleable(checkbox.isChecked, role = Role.Checkbox) { onCheck(checkbox.offset, it) }
        .heightIn(min = 48.dp),
) {
    Checkbox(checkbox.isChecked, onCheckedChange = null)
    BlockText(block, isDone = checkbox.isChecked)
}

@Composable
private fun ListLine(block: MarkdownBlock, marker: String, modifier: Modifier = Modifier) =
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        Text(marker, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.widthIn(min = 12.dp))
        BlockText(block)
    }

@Composable
private fun BlockText(block: MarkdownBlock, modifier: Modifier = Modifier, isDone: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val isHeading = block.type in Type.HEADING_1..Type.HEADING_3
    Text(
        text = block.text,
        color = if (isDone || block.type == Type.QUOTE) scheme.onSurfaceVariant else scheme.onSurface,
        style = block.type.style(),
        textDecoration = if (isDone) TextDecoration.LineThrough else null,
        modifier = modifier.then(
            when {
                isHeading -> Modifier.padding(top = 4.dp).semantics { heading() }

                block.type == Type.CODE ->
                    Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(8.dp)

                else -> Modifier
            },
        ),
    )
}

@Composable
private fun Type.style(): TextStyle = with(MaterialTheme.typography) {
    when (this@style) {
        Type.HEADING_1 -> titleLarge.copy(fontWeight = FontWeight.Bold)
        Type.HEADING_2 -> titleLarge
        Type.HEADING_3 -> titleMedium.copy(fontWeight = FontWeight.Bold)
        Type.CODE -> bodyMedium.copy(fontFamily = FontFamily.Monospace)
        else -> bodyLarge
    }
}
