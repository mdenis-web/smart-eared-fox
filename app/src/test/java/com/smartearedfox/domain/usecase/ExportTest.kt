package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ExportTest {
    @Test
    fun `text has the title and the markdown`() {
        assertEquals(lines("Shop", "", "- [ ] milk"), note("Shop", "- [ ] milk\n").toPlainText())
        assertEquals("only text", note("", "only text").toPlainText())
        assertEquals("only title", note("only title", "").toPlainText())
        val notes = listOf(note("a", "1"), note("", "2"))
        assertEquals(lines("Ideas", "", "a", "", "1", "", "2"), PAGE.toPlainText(notes))
    }

    @Test
    fun `file of a note keeps its data and body`() {
        val file = note("""Say "hi" \ bye""", lines("- [ ] milk", "  - [x] bread"), lang = "ru").toFile("")
        val expected = lines(
            "---",
            "id: n",
            """title: "Say \"hi\" \\ bye"""",
            "created: 2027-01-01T00:00:00Z",
            "updated: 2027-01-02T00:00:00Z",
            "lang: ru",
            "---",
            "",
            "- [ ] milk",
            "  - [x] bread",
            "",
        )
        assertEquals(expected, file.content)
    }

    @Test
    fun `transcript is not given to other people`() =
        assertFalse("secret" in note("a", "b").copy(transcript = "secret").toFile("").content)

    @Test
    fun `file of a page has all notes`() {
        val expected = lines(
            "---",
            "title: \"Ideas\"",
            "created: 2027-01-01T00:00:00Z",
            "updated: 2027-01-01T00:00:00Z",
            "notes: 2",
            "---",
            "",
            "## a",
            "",
            "1",
            "",
            "---",
            "",
            "2",
            "",
        )
        assertEquals(expected, PAGE.toFile(listOf(note("a", "1"), note("", "2"))).content)
    }

    @Test
    fun `names of files are safe`() {
        assertEquals("Врач.md", note("Врач", "").toFile("").name)
        assertEquals("a b c.md", note("a/b: c?", "").toFile("").name)
        assertEquals("etc passwd.md", note("../../etc/passwd", "").toFile("").name)
        assertEquals("first words.md", note("", "text").toFile("first words").name)
        assertEquals("note.md", note("...", "").toFile("").name)
        assertEquals(60 + ".md".length, note("x".repeat(100), "").toFile("").name.length)
        assertEquals("x".repeat(59) + ".md", note("x".repeat(59) + "🦊", "").toFile("").name)
    }

    private fun lines(vararg lines: String) = lines.joinToString("\n")

    private fun note(title: String, body: String, lang: String? = null) = Note(
        id = "n",
        pageId = "p",
        title = title,
        body = body,
        transcript = null,
        speechLang = lang,
        createdAt = Instant.parse("2027-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2027-01-02T00:00:00Z"),
    )

    private companion object {
        val START: Instant = Instant.parse("2027-01-01T00:00:00Z")
        val PAGE = Page("p", "Ideas", PageColor.SAGE, false, START, START)
    }
}
