package com.smartearedfox.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.domain.model.ImportedNote
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.RestoredCount
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.domain.repository.NotebookTitleRepository
import com.smartearedfox.domain.usecase.EraseOldTrash
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotebookDatabaseTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clock = TestClock()
    private lateinit var database: NotebookDatabase
    private lateinit var pages: RoomPageRepository
    private lateinit var notes: RoomNoteRepository
    private lateinit var trash: RoomTrashRepository
    private lateinit var drafts: RoomVoiceDraftRepository

    @Before
    fun open() {
        // A real file: the text must be there after the app starts again.
        database = Room.databaseBuilder(context, NotebookDatabase::class.java, NAME).build()
        pages = RoomPageRepository(database.pages(), clock)
        notes = RoomNoteRepository(database.notes(), clock)
        trash = RoomTrashRepository(database.trash(), clock)
        drafts = RoomVoiceDraftRepository(database.drafts(), clock)
    }

    @After
    fun delete() {
        database.close()
        context.deleteDatabase(NAME)
    }

    private fun reopen() {
        database.close()
        open()
    }

    @Test
    fun everythingIsThereAfterRestart() = runTest {
        val page = pages.add("Идеи", PageColor.LILAC)
        val note = notes.add(page.id, "Лис", "- [ ] молоко\n- [x] хлеб")
        val draft = VoiceDraft("d", page.id, "купить", "ru", clock.instant())
        drafts.save(draft)
        reopen()
        assertEquals(listOf(page), pages.pages.first())
        assertEquals(listOf(note), notes.notes(page.id).first())
        assertEquals(listOf(draft), drafts.drafts.first())
    }

    @Test
    fun quickChecksDoNotUndoEachOther() = runTest {
        val page = pages.add("a", PageColor.SAGE)
        val note = notes.add(page.id, "", "- [ ] a\n- [ ] b")
        notes.check(note.id, offset = 2, isChecked = true)
        notes.check(note.id, offset = 10, isChecked = true)
        notes.check(note.id, offset = 5, isChecked = true)
        assertEquals("- [x] a\n- [x] b", notes.find(note.id)?.body)
    }

    @Test
    fun pagesKeepTheChosenOrderAndPinnedOnesComeFirst() = runTest {
        val (a, b, c) = listOf("a", "b", "c").map { pages.add(it, PageColor.SAGE) }
        assertEquals(listOf("a", "b", "c"), titles())
        pages.reorder(listOf(c.id, a.id))
        assertEquals(listOf("c", "a", "b"), titles())
        pages.setPinned(b.id, true)
        assertEquals(listOf("b", "c", "a"), titles())
        pages.add("d", PageColor.SAGE)
        assertEquals(listOf("b", "c", "a", "d"), titles())
    }

    @Test
    fun firstPageIsAddedOnlyToNewNotebook() = runTest {
        pages.addFirst("Notes", PageColor.ORANGE)
        pages.addFirst("Notes", PageColor.ORANGE)
        val page = pages.pages.first().single()
        trash.deletePage(page.id)
        pages.addFirst("Notes", PageColor.ORANGE)
        assertEquals(emptyList<Page>(), pages.pages.first())
    }

    @Test
    fun pageIsEdited() = runTest {
        val page = page()
        clock.now += Duration.ofHours(1)
        pages.edit(page.id, "Работа", PageColor.AMBER)
        val expected = page.copy(title = "Работа", color = PageColor.AMBER, updatedAt = clock.now)
        assertEquals(listOf(expected), pages.pages.first())
    }

    @Test
    fun newNotesComeFirstAlsoWithinOneMillisecond() = runTest {
        val page = page()
        listOf("1", "2").forEach { notes.add(page.id, it, "") }
        clock.now += Duration.ofMinutes(1)
        notes.add(page.id, "3", "")
        assertEquals(listOf("3", "2", "1"), notes.notes(page.id).first().map(Note::title))
    }

    @Test
    fun editingChangesTheDateButNotTheTranscript() = runTest {
        val page = page()
        drafts.save(VoiceDraft("d", null, "э-э молоко", "ru", clock.instant()))
        val note = checkNotNull(drafts.confirm("d", page.id, "", "Молоко"))
        clock.now += Duration.ofHours(1)
        notes.edit(note.id, "Купить", "Молоко и хлеб")
        val expected = note.copy(title = "Купить", body = "Молоко и хлеб", updatedAt = clock.now)
        assertEquals(expected, notes.find(note.id))
        assertEquals("э-э молоко", expected.transcript)
    }

    @Test
    fun deletedPageReturnsWithItsNotesExceptThoseDeletedBefore() = runTest {
        val page = page()
        val kept = notes.add(page.id, "kept", "")
        val deleted = notes.add(page.id, "deleted", "")
        trash.deleteNote(deleted.id)
        trash.deletePage(page.id)
        assertEquals(emptyList<Page>(), pages.pages.first())
        assertEquals(emptyList<Note>(), notes.notes(page.id).first())
        val inTrash = trash.trash.first()
        assertEquals(listOf(page.id), inTrash.pages.map { it.item.id })
        assertEquals(listOf(deleted.id), inTrash.notes.map { it.item.id })
        reopen()
        trash.restorePage(page.id)
        assertEquals(listOf(kept), notes.notes(page.id).first())
    }

    @Test
    fun noteReturnsToAnotherPageWhenItsOwnIsDeleted() = runTest {
        val old = page()
        val other = page()
        val note = notes.add(old.id, "note", "text")
        trash.deleteNote(note.id)
        trash.deletePage(old.id)
        trash.restoreNote(note.id, other.id)
        trash.erase(clock.now + Duration.ofDays(1))
        assertEquals(listOf(note.copy(pageId = other.id)), notes.notes(other.id).first())
    }

    @Test
    fun movedNoteIsOnlyOnTheNewPage() = runTest {
        val from = page()
        val to = page()
        val note = notes.add(from.id, "note", "text")
        notes.move(note.id, to.id)
        assertEquals(emptyList<Note>(), notes.notes(from.id).first())
        assertEquals(listOf(note.id), notes.notes(to.id).first().map(Note::id))
    }

    @Test
    fun trashIsErasedOnlyAfterItsTime() = runTest {
        val page = page()
        val old = notes.add(page.id, "old", "")
        val recent = notes.add(page.id, "recent", "")
        val live = notes.add(page.id, "live", "")
        trash.deleteNote(old.id)
        clock.now += Duration.ofDays(20)
        trash.deleteNote(recent.id)
        // The second deletion does not prolong the term.
        trash.deleteNote(old.id)
        clock.now += Duration.ofDays(11)
        EraseOldTrash(trash, clock)()
        assertNull(notes.find(old.id))
        assertNotNull(notes.find(recent.id))
        assertEquals(listOf(live), notes.notes(page.id).first())
    }

    @Test
    fun failedConfirmationKeepsTheDraft() = runTest {
        val draft = VoiceDraft("d", "erased page", "важный текст", "ru", clock.instant())
        drafts.save(draft)
        val error = runCatching { drafts.confirm("d", "erased page", "", "важный текст") }.exceptionOrNull()
        assertThrows(SQLiteConstraintException::class.java) { throw checkNotNull(error) }
        assertEquals(listOf(draft), drafts.drafts.first())
    }

    @Test
    fun confirmedDraftDisappears() = runTest {
        val page = page()
        drafts.save(VoiceDraft("d", page.id, "мол", "ru", clock.instant()))
        drafts.save(VoiceDraft("d", page.id, "молоко", "ru", clock.instant()))
        val note = drafts.confirm("d", page.id, "", "Молоко")
        assertEquals("молоко", note?.transcript)
        assertEquals(emptyList<VoiceDraft>(), drafts.drafts.first())
        assertNull(drafts.confirm("d", page.id, "", "Молоко"))
        assertEquals(listOf(note), notes.notes(page.id).first())
    }

    @Test
    fun wordsDictatedInTheEditorStayInTheTranscript() = runTest {
        val note = notes.add(page().id, "", "Молоко и хлеб")
        drafts.save(VoiceDraft("1", note.pageId, "э-э молоко", "ru", clock.instant()))
        drafts.save(VoiceDraft("2", note.pageId, "and bread", "en", clock.instant()))
        drafts.addToNote("1", note.id)
        drafts.addToNote("2", note.id)
        val changed = checkNotNull(notes.find(note.id))
        assertEquals(listOf("э-э молоко\nand bread", "ru"), listOf(changed.transcript, changed.speechLang))
        assertEquals(emptyList<VoiceDraft>(), drafts.drafts.first())
        drafts.save(VoiceDraft("3", note.pageId, "потерянный", "ru", clock.instant()))
        drafts.addToNote("3", "no such note")
        assertEquals("3", drafts.drafts.first().single().id)
    }

    @Test
    fun unknownColorBecomesTheDefault() = runTest {
        database.pages().insert(PageEntity("p", "From the future", "TEAL", 0, false, 0, 0, null))
        assertEquals(PageColor.ORANGE, pages.pages.first().single().color)
    }

    @Test
    fun importedNotesKeepTheirOrderAndDates() = runTest {
        val imports = RoomImportRepository(database.imports(), clock)
        val old = ImportedNote("old", "", "ru", clock.now.minusSeconds(60), clock.now.minusSeconds(30))
        val pageId = imports.addPage(
            "File",
            PageColor.LILAC,
            listOf(ImportedNote("a", "1"), ImportedNote("b", "2"), old),
        )
        assertEquals("File", pages.pages.first().single().title)
        val added = notes.notes(pageId).first()
        assertEquals(listOf("a", "b", "old"), added.map { it.title })
        assertEquals(listOf(old.createdAt, old.updatedAt), added.last().let { listOf(it.createdAt, it.updatedAt) })
        val ids = imports.add(pageId, listOf(ImportedNote("c", "3")))
        assertEquals("3", notes.find(ids.single())?.body)
        assertEquals(4, notes.notes(pageId).first().size)
    }

    @Test
    fun copyIsTheSameOnAnotherPhone() = runTest {
        val title = TestTitle()
        val backups = RoomBackupRepository(database.backup(), title)
        val ideas = pages.add("Идеи", PageColor.LILAC)
        val work = pages.add("Работа", PageColor.SAND)
        pages.setPinned(work.id, true)
        // Three notes of the same moment keep their order.
        repeat(3) { notes.add(ideas.id, "$it", "- [ ] $it") }
        trash.deleteNote(notes.add(ideas.id, "deleted", "").id)
        title.setTitle("Моя тетрадь")
        val copy = backups.read()
        assertEquals(3, copy.noteCount)

        database.clearAllTables()
        title.setTitle(null)
        pages.addFirst("Идеи", PageColor.ORANGE)
        assertEquals(RestoredCount(3, 0), backups.count(copy))
        assertEquals(RestoredCount(3, 0), backups.restore(copy))
        assertEquals(copy, backups.read())
        assertEquals(RestoredCount(0, 0), backups.restore(copy))
        assertEquals(copy, backups.read())
    }

    private class TestTitle : NotebookTitleRepository {
        override val title = MutableStateFlow<String?>(null)

        override fun setTitle(title: String?) {
            this.title.value = title
        }
    }

    private suspend fun page() = pages.add("page", PageColor.SAND)

    private suspend fun titles() = pages.pages.first().map(Page::title)

    private class TestClock : Clock() {
        var now: Instant = Instant.parse("2027-01-01T00:00:00Z")

        override fun instant() = now

        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId): Clock = this
    }

    private companion object {
        const val NAME = "test.db"
    }
}
