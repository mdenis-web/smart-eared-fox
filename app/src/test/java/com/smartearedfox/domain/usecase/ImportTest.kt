package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.ImportedFile
import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportTest {
    @Test
    fun `exported note comes back`() {
        val note = note("""Say "hi" \ bye""", text("    code", "", "---", "", "- [ ] milk"))
        val expected = ImportedNote(note.title, note.body, "ru", note.createdAt, note.updatedAt)
        assertEquals(ImportedFile(note.title, listOf(expected)), note.toFile("").toImport())
    }

    @Test
    fun `note without a title stays so, and its page is named after the file`() {
        val file = note("", "buy milk").toFile("buy milk").toImport()
        assertEquals("buy milk", file.title)
        assertEquals("", file.notes.single().title)
    }

    @Test
    fun `exported page gives its notes back`() {
        val page = Page("p", "Ideas", PageColor.SAGE, false, START, START)
        val file = page.toFile(listOf(note("a", "1\n2"), note("", "text"), note("only title", ""))).toImport()
        val notes = listOf(ImportedNote("a", "1\n2"), ImportedNote("", "text"), ImportedNote("only title", ""))
        assertEquals(ImportedFile("Ideas", notes), file)
        assertEquals(ImportedFile("Ideas", emptyList()), page.toFile(emptyList()).toImport())
    }

    @Test
    fun `any other file is one note`() {
        val text = text("one", "", "---", "", "## two", "", "three")
        assertEquals(ImportedFile("My file", listOf(ImportedNote("My file", text))), read(text, "My file.md"))
        assertEquals(
            listOf(ImportedNote("Head", "text")),
            read(listOf("# Head", "", "text", "").joinToString("\r\n")).notes,
        )
        assertEquals(listOf(ImportedNote("f", "#tag text")), read("#tag text").notes)
        assertEquals(listOf(ImportedNote("f", "")), read("").notes)
    }

    @Test
    fun `front matter of other apps is understood as far as possible`() {
        val text = text(
            "\uFEFF---",
            "title: 'It''s me'",
            "tags:",
            "  - a",
            "lang: Klingon!",
            "created: yesterday",
            "---",
            "text",
        )
        assertEquals(ImportedFile("It's me", listOf(ImportedNote("It's me", "text"))), read(text))
        assertEquals(
            listOf(ImportedNote("Head", "text")),
            read(text("---", "tags: [a]", "---", "# Head", "text")).notes,
        )
    }

    @Test
    fun `lines between dividers are not front matter`() {
        val text = text("---", "some words", "---", "text")
        assertEquals(text, read(text).notes.single().body)
    }

    private fun text(vararg lines: String) = lines.joinToString("\n")

    private fun read(text: String, name: String = "f.txt") = MarkdownFile(name, text).toImport()

    private fun note(title: String, body: String) =
        Note("n", "p", title, body, "secret", "ru", START, START.plusSeconds(5))

    private companion object {
        val START: Instant = Instant.parse("2027-01-01T00:00:00Z")
    }
}
