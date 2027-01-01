package com.smartearedfox.data

import com.smartearedfox.domain.model.MarkdownFile
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipTest {
    private val files = List(3) { MarkdownFile("Идеи/Лис $it.md", "текст $it ".repeat(1_000)) }
    private val zip = ByteArrayOutputStream().also(files::writeZip).toByteArray()

    @Test
    fun `files come back`() = assertEquals(ZipContent.Files(files), zip.inputStream().readZip())

    @Test
    fun `damaged copy names the file`() {
        val broken = zip.copyOf()
        // The middle of the second file.
        broken[zip.size / 2 - 40] = (broken[zip.size / 2 - 40] + 1).toByte()
        assertTrue(broken.inputStream().readZip() is ZipContent.Damaged)
        assertEquals(ZipContent.Damaged(files[0].name), zip.copyOf(80).inputStream().readZip())
    }

    @Test
    fun `other files are not a copy`() {
        assertEquals(ZipContent.NotZip, "# just a note".byteInputStream().readZip())
        assertEquals(ZipContent.NotZip, ByteArray(0).inputStream().readZip())
    }
}
