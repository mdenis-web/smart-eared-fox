package com.smartearedfox.presentation.editor

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Test

/** In these texts `<` and `>` are the ends of the selection, `|` is the cursor. */
class FormattingTest {
    @Test
    fun `bold and italic are put around the selection and removed`() {
        change("a <b> c", "a **<b>** c") { toggleAround(BOLD) }
        change("a **<b>** c", "a <b> c") { toggleAround(BOLD) }
        change("a <b >c", "a *<b>* c") { toggleAround(ITALIC) }
        change("|", "**|**") { toggleAround(BOLD) }
        change("**|**", "|") { toggleAround(BOLD) }
    }

    @Test
    fun `bold and italic do not break each other`() {
        change("**<b>**", "***<b>***") { toggleAround(ITALIC) }
        change("***<b>***", "**<b>**") { toggleAround(ITALIC) }
        change("***<b>***", "*<b>*") { toggleAround(BOLD) }
        change("*<b>*", "***<b>***") { toggleAround(BOLD) }
    }

    @Test
    fun `mark of a line is added, replaced and removed`() {
        change("a\nb|c\nd", "a\n- b|c\nd") { toggleLines(LineMark.LIST) }
        change("- b|c", "- [ ] b|c") { toggleLines(LineMark.CHECKBOX) }
        change("- [x] b|c", "b|c") { toggleLines(LineMark.CHECKBOX) }
        change("  1. b|", "  - b|") { toggleLines(LineMark.LIST) }
        change("## b|", "b|") { toggleLines(LineMark.HEADING) }
        change("|", "- [ ] |") { toggleLines(LineMark.CHECKBOX) }
        change("- |", "|") { toggleLines(LineMark.LIST) }
    }

    @Test
    fun `all selected lines get the mark`() {
        val after = listOf("<- [ ] a", "", "- [ ] b>", "c").joinToString("\n")
        change(listOf("<a", "", "- b>", "c").joinToString("\n"), after) { toggleLines(LineMark.CHECKBOX) }
        change("<- a\n- b>", "<a\nb>") { toggleLines(LineMark.LIST) }
    }

    private fun change(before: String, after: String, action: TextFieldState.() -> Unit) {
        val state = TextFieldState(before.filter { it !in MARKS }, before.selection())
        state.action()
        assertEquals(after.filter { it !in MARKS } to after.selection(), state.text.toString() to state.selection)
    }

    private fun String.selection(): TextRange {
        val cursor = indexOf('|')
        return if (cursor >= 0) TextRange(cursor) else TextRange(indexOf('<'), indexOf('>') - 1)
    }

    private companion object {
        const val MARKS = "<>|"
    }
}
