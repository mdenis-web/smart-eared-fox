package com.smartearedfox.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CheckboxTest {
    @Test
    fun `only the mark changes`() {
        val text = "- [ ] milk\n- [X] bread"
        assertEquals("- [x] milk\n- [X] bread", text.withCheckbox(2, true))
        assertEquals("- [ ] milk\n- [ ] bread", text.withCheckbox(13, false))
    }

    @Test
    fun `changed text is not touched`() {
        assertNull("- milk".withCheckbox(2, true))
        assertNull("- [ ".withCheckbox(2, true))
        assertNull("".withCheckbox(2, true))
        assertNull("[ ]".withCheckbox(-1, true))
    }
}
