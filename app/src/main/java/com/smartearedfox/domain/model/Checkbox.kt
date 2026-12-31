package com.smartearedfox.domain.model

private val CHECKBOX = Regex("""\[[ xX]]""")

/** Marks the `[ ]` at [offset]. Returns null if it is not there: the text has changed since it was shown. */
fun String.withCheckbox(offset: Int, isChecked: Boolean): String? {
    if (offset !in indices || !CHECKBOX.matchesAt(this, offset)) return null
    return replaceRange(offset + 1, offset + 2, if (isChecked) "x" else " ")
}
