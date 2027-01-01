package com.smartearedfox.presentation.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange

internal const val BOLD = "**"
internal const val ITALIC = "*"

/** Marks at the start of a line. */
internal enum class LineMark(val text: String) { HEADING("# "), LIST("- "), CHECKBOX("- [ ] ") }

/** Puts dictated [words] after the cursor or the selected text, which stays. */
internal fun TextFieldState.insertWords(words: String) = edit {
    val at = selection.max
    val text = asCharSequence()
    val before = if (at > 0 && !text[at - 1].isWhitespace()) " " else ""
    val after = if (at < length && text[at].isLetterOrDigit()) " " else ""
    replace(at, at, before + words + after)
    selection = TextRange(at + before.length + words.length)
}

/** Groups: spaces, the bullet or number, the checkbox. */
private val LIST_ITEM = Regex("""^(\s*)([-*+]|\d{1,9}[.)])( \[[ xX]])? """)
private val LINE_MARK = Regex("""^\s*(#{1,6} |([-*+]|\d{1,9}[.)]) (\[[ xX]] )?)""")

/** Puts [marker] around the selection, or removes it if it is there. */
internal fun TextFieldState.toggleAround(marker: String) = edit {
    val text = asCharSequence()
    var start = selection.min
    var end = selection.max
    // Markdown does not see the marks if there is a space inside them.
    while (start < end && text[start].isWhitespace()) start++
    while (start < end && text[end - 1].isWhitespace()) end--
    if (isInside(marker, start, end)) {
        replace(end, end + marker.length, "")
        replace(start - marker.length, start, "")
        selection = TextRange(start - marker.length, end - marker.length)
    } else {
        replace(end, end, marker)
        replace(start, start, marker)
        selection = TextRange(start + marker.length, end + marker.length)
    }
}

private fun TextFieldBuffer.isInside(marker: String, start: Int, end: Int): Boolean {
    val text = asCharSequence()
    val stars = minOf(
        text.subSequence(0, start).takeLastWhile { it == '*' }.length,
        text.subSequence(end, length).takeWhile { it == '*' }.length,
    )
    // Three stars are bold and italic together.
    return if (marker == ITALIC) stars % 2 == 1 else stars >= marker.length
}

/** Gives [mark] to all selected lines instead of their old marks, or removes it if all of them have it. */
internal fun TextFieldState.toggleLines(mark: LineMark) = edit {
    val text = toString()
    val start = text.lastIndexOf('\n', selection.min - 1) + 1
    val end = text.indexOf('\n', selection.max).let { if (it < 0) length else it }
    val lines = text.substring(start, end).split('\n')
    val isSingle = lines.size == 1
    val isMarked = lines.filter { isSingle || it.isNotBlank() }.all { it.kind() == mark }
    val cursor = selection
    val changed = lines.joinToString("\n") { line ->
        val spaces = line.takeWhile { it == ' ' }
        val content = LINE_MARK.replaceFirst(line, "").removePrefix(if (LINE_MARK in line) "" else spaces)
        when {
            line.isBlank() && !isSingle -> line
            isMarked -> spaces + content
            else -> spaces + mark.text + content
        }
    }
    replace(start, end, changed)
    selection = if (isSingle) {
        TextRange((cursor.max + changed.length - (end - start)).coerceIn(start, start + changed.length))
    } else {
        TextRange(start, start + changed.length)
    }
}

private fun String.kind(): LineMark? {
    val mark = LINE_MARK.find(this)?.value?.trimStart() ?: return null
    return when {
        mark.startsWith("#") -> LineMark.HEADING
        mark.endsWith("] ") -> LineMark.CHECKBOX
        mark.first().isDigit() -> null
        else -> LineMark.LIST
    }
}

/** A new line in a list starts with the next item, and Enter in an empty item ends the list. */
@OptIn(ExperimentalFoundationApi::class)
internal val ContinueList = InputTransformation {
    if (changes.changeCount == 1 && changes.getOriginalRange(0).collapsed) {
        val range = changes.getRange(0)
        if (range.length == 1 && asCharSequence()[range.min] == '\n') continueList(range.min)
    }
}

private fun TextFieldBuffer.continueList(lineEnd: Int) {
    val text = asCharSequence()
    val lineStart = text.subSequence(0, lineEnd).lastIndexOf('\n') + 1
    val line = text.subSequence(lineStart, lineEnd)
    val item = LIST_ITEM.find(line) ?: return
    val (spaces, marker, checkbox) = item.destructured
    if (line.length == item.value.length) {
        replace(lineStart, lineEnd + 1, "")
        selection = TextRange(lineStart)
    } else {
        val number = marker.dropLast(1).toLongOrNull()
        val next = if (number == null) marker else "${number + 1}${marker.last()}"
        val start = spaces + next + (if (checkbox.isEmpty()) "" else " [ ]") + " "
        replace(lineEnd + 1, lineEnd + 1, start)
        selection = TextRange(lineEnd + 1 + start.length)
    }
}
