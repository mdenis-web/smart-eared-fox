package com.smartearedfox.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PickedFilesTest {
    @Test
    fun `only text in utf-8 is accepted`() {
        assertEquals("Лис 🦊", "Лис 🦊".toByteArray().toText())
        assertNull("Лис".toByteArray(charset("windows-1251")).toText())
        assertNull(byteArrayOf(80, 75, 3, 4, 0, 0).toText())
    }
}
