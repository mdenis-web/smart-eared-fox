package com.smartearedfox.presentation.markdown

import androidx.compose.ui.text.AnnotatedString

/** A part of a note that stands on its own lines. */
internal data class MarkdownBlock(
    val type: Type,
    val text: AnnotatedString,
    /** How deep it is in lists and quotes. */
    val indent: Int = 0,
    /** A bullet or a number of a list item. */
    val marker: String? = null,
    val checkbox: Checkbox? = null,
) {
    enum class Type { HEADING_1, HEADING_2, HEADING_3, TEXT, QUOTE, CODE, LINE }

    /** @property offset the place of `[ ]` in the text of the note. */
    data class Checkbox(val offset: Int, val isChecked: Boolean)
}
