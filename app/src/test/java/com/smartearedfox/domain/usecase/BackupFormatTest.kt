package com.smartearedfox.domain.usecase

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.BackupPage
import com.smartearedfox.domain.model.MarkdownFile
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.BackupFile
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BackupFormatTest {
    @Test
    fun `everything comes back as it was`() {
        val odd = lines("", "  code  ", "---", "title: no", "---", "# Head", "", " ")
        val transcript = lines("""э-э "купить" \n""", "---", "\tмолоко\u2028 и хлеб")
        val backup = Backup(
            title = """Моя "тетрадь" """,
            pages = listOf(
                BackupPage(
                    page("a", "Идеи", PageColor.LILAC).copy(isPinned = true),
                    listOf(
                        note("1", "a", """Лис: он \ "она" """, odd, transcript),
                        note("2", "a", "", ""),
                        note("3", "a", "", odd),
                    ),
                ),
                BackupPage(page("b", "идеи"), listOf(note("4", "b", "x", "b"), note("5", "b", "X", "c"))),
                BackupPage(page("c", "///"), emptyList()),
            ),
        )
        val files = backup.toFiles(START)
        assertEquals(files.size, files.map { it.name.lowercase() }.toSet().size)
        assertEquals("notebook.json", files.last().name)
        assertEquals(BackupFile.Ready(backup), files.toBackup())
        assertEquals(BackupFile.Ready(Backup(null, emptyList())), Backup(null, emptyList()).toFiles(START).toBackup())
    }

    @Test
    fun `missing values get defaults and unknown ones are ignored`() {
        val page = """{"folder":"Ideas","color":"PINK","x":{}}"""
        val notebook = """{"format":1,"new":[1],"saved":"$START","pages":[$page,7]}"""
        val note = MarkdownFile("Ideas/a.md", lines("---", "mood: good", "---", "text"))
        val backup = ready(note, MarkdownFile("notebook.json", notebook)).pages.single()
        assertEquals("Ideas", backup.page.title)
        assertEquals(PageColor.ORANGE, backup.page.color)
        assertEquals("text", backup.notes.single().body)
        assertEquals(START, backup.notes.single().updatedAt)
    }

    @Test
    fun `files added by hand get the same ids every time`() {
        val files = arrayOf(
            MarkdownFile("New/a.md", "text"),
            MarkdownFile("New/b.md", lines("---", "id: 1", "---", "")),
            MarkdownFile("New/b copy.md", lines("---", "id: 1", "---", "")),
            MarkdownFile("__MACOSX/New/._a.md", "x"),
            MarkdownFile(".obsidian/b.md", "x"),
            MarkdownFile("notebook.json", """{"format":1}"""),
        )
        val page = ready(*files).pages.single()
        assertEquals("New", page.page.title)
        assertEquals(3, page.notes.map(Note::id).toSet().size)
        assertEquals(page, ready(*files).pages.single())
        assertNotEquals(page.page.id, page.notes.first().id)
    }

    @Test
    fun `other files are refused`() {
        fun read(json: String) = listOf(MarkdownFile("notebook.json", json)).toBackup()
        assertEquals(BackupFile.NewerVersion, read("""{"format":2}"""))
        assertEquals(BackupFile.Damaged("notebook.json"), read("""{"format":1"""))
        assertEquals(BackupFile.Damaged("notebook.json"), read("[]"))
        assertEquals(BackupFile.NotBackup, emptyList<MarkdownFile>().toBackup())
        // The list of pages is written last.
        assertEquals(BackupFile.Damaged("notebook.json"), listOf(MarkdownFile("a/b.md", "")).toBackup())
    }

    private fun ready(vararg files: MarkdownFile) = (files.toList().toBackup() as BackupFile.Ready).backup

    private fun lines(vararg lines: String) = lines.joinToString("\n")

    private fun page(id: String, title: String, color: PageColor = PageColor.SAGE) =
        Page(id, title, color, false, START, START.plusMillis(1))

    private fun note(id: String, pageId: String, title: String, body: String, transcript: String? = null) =
        Note(id, pageId, title, body, transcript, transcript?.let { "ru" }, START, START.plusMillis(5))

    private companion object {
        val START: Instant = Instant.parse("2027-01-01T00:00:00Z")
    }
}
