package com.smartearedfox.presentation.pages

import org.junit.Assert.assertEquals
import org.junit.Test

class LongTextTest {
    @Test
    fun `short text is shown whole`() = assertEquals("a\nb", "a\nb".beginning(SHOWN_LENGTH))

    @Test
    fun `long text ends with a whole line`() {
        val line = "a".repeat(SHOWN_LENGTH - 5)
        assertEquals(line, "$line\nsecond line".beginning(SHOWN_LENGTH))
    }

    @Test
    fun `every step shows more of one endless line`() {
        val text = "title\n" + "a".repeat(3 * SHOWN_LENGTH)
        assertEquals(2 * SHOWN_LENGTH, text.beginning(2 * SHOWN_LENGTH).length)
    }

    @Test
    fun `emoji is not cut in two`() {
        val text = "a".repeat(SHOWN_LENGTH - 1) + "🦊"
        assertEquals(SHOWN_LENGTH - 1, text.beginning(SHOWN_LENGTH).length)
    }
}
