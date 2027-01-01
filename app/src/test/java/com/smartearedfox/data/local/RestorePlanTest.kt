package com.smartearedfox.data.local

import com.smartearedfox.domain.model.Backup
import com.smartearedfox.domain.model.BackupPage
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.RestoredCount
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestorePlanTest {
    private val backup = Backup(null, listOf(BackupPage(page("p"), listOf(note("n", "copy")))))

    @Test
    fun `only a newer note replaces the one on the phone`() {
        listOf(TIME - 1 to "copy", TIME to null, TIME + 1 to null).forEach { (updatedAt, expected) ->
            val plan = backup.toPlan(listOf(pageRow("p")), listOf(noteRow("n", updatedAt)))
            assertEquals(expected, plan.notes.singleOrNull()?.body)
            assertEquals(RestoredCount(0, if (expected == null) 0 else 1), plan.count)
        }
    }

    @Test
    fun `deleted note returns with its latest text`() {
        val deleted = noteRow("n", TIME + 1).copy(pageId = "other", deletedAtMs = 9)
        val plan = backup.toPlan(listOf(pageRow("p"), pageRow("other")), listOf(deleted))
        assertEquals(listOf(deleted.copy(pageId = "p", deletedAtMs = null)), plan.notes)
        assertEquals(RestoredCount(1, 0), plan.count)
    }

    @Test
    fun `deleted page returns with its notes`() {
        val plan = backup.toPlan(listOf(pageRow("p").copy(deletedAtMs = 9)), listOf(noteRow("n", TIME)))
        assertNull(plan.pages.single().deletedAtMs)
        assertEquals(RestoredCount(1, 0), plan.count)
    }

    @Test
    fun `new pages come after the old ones, and only an untouched first page goes`() {
        val old = pageRow("old")
        assertEquals("old", backup.toPlan(listOf(old), emptyList()).extraPageId)
        assertEquals(1, backup.toPlan(listOf(old), emptyList()).pages.single().position)
        assertNull(backup.toPlan(listOf(old.copy(updatedAtMs = TIME + 1)), emptyList()).extraPageId)
        assertNull(backup.toPlan(listOf(old), listOf(noteRow("x", TIME).copy(pageId = "old"))).extraPageId)
        assertNull(Backup(null, emptyList()).toPlan(listOf(old), emptyList()).extraPageId)
        assertNull(backup.toPlan(listOf(pageRow("p")), emptyList()).extraPageId)
    }

    private fun page(id: String) =
        Page(id, id, PageColor.SAGE, false, Instant.ofEpochMilli(TIME), Instant.ofEpochMilli(TIME))

    private fun note(id: String, body: String) =
        Note(id, "p", "", body, null, null, Instant.ofEpochMilli(TIME), Instant.ofEpochMilli(TIME))

    private fun pageRow(id: String) = PageEntity(id, id, "SAGE", 0, false, TIME, TIME, null)

    private fun noteRow(id: String, updatedAt: Long) =
        NoteEntity(id, "p", "", "phone", null, null, TIME, updatedAt, null)

    private companion object {
        const val TIME = 1_000L
    }
}
