package com.smartearedfox.presentation.pages

import androidx.lifecycle.SavedStateHandle
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.NotebookTitleRepository
import com.smartearedfox.domain.repository.PageRepository
import com.smartearedfox.domain.repository.TrashRepository
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PagesViewModelTest {
    private val pages = FakePages()
    private val saved = SavedStateHandle()
    private val title = FakeTitle()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `new notebook gets one page`() = runTest {
        val viewModel = open()
        assertNull(viewModel.state.value?.selected)
        viewModel.onOpen("Notes")
        viewModel.onOpen("Notes")
        assertEquals(listOf("Notes"), viewModel.state.value?.pages?.map(Page::title))
        assertEquals("Notes", viewModel.state.value?.selected?.title)
    }

    @Test
    fun `selected page is open with its own notes`() = runTest {
        pages.pages.value = listOf(page("a"), page("b"))
        val viewModel = open()
        assertEquals(listOf("note of a"), viewModel.state.value?.notes?.map(Note::title))
        viewModel.onPageSelect("b")
        assertEquals("b", viewModel.state.value?.selected?.id)
        assertEquals(listOf("note of b"), viewModel.state.value?.notes?.map(Note::title))
    }

    @Test
    fun `selected page stays open after the process is restarted`() = runTest {
        pages.pages.value = listOf(page("a"), page("b"))
        open().onPageSelect("b")
        assertEquals("b", open().state.value?.selected?.id)
    }

    @Test
    fun `first page opens when the selected one is deleted`() = runTest {
        pages.pages.value = listOf(page("a"), page("b"))
        val viewModel = open()
        viewModel.onPageSelect("b")
        pages.pages.value = listOf(page("a"))
        assertEquals("a", viewModel.state.value?.selected?.id)
        pages.pages.value = emptyList()
        assertEquals(PagesState(emptyList(), null, emptyList()), viewModel.state.value)
    }

    @Test
    fun `new page opens at once`() = runTest {
        pages.pages.value = listOf(page("a"))
        val viewModel = open()
        viewModel.onPageAdd("b", PageColor.LILAC)
        assertEquals("b", viewModel.state.value?.selected?.id)
    }

    @Test
    fun `restored page opens again`() = runTest {
        pages.pages.value = listOf(page("a"), page("b"))
        val viewModel = open()
        viewModel.onPageSelect("b")
        viewModel.onPageDelete("b")
        assertEquals("a", viewModel.state.value?.selected?.id)
        viewModel.onPageRestore("b")
        assertEquals("b", viewModel.state.value?.selected?.id)
    }

    @Test
    fun `open page stays open when it moves in the row`() = runTest {
        pages.pages.value = listOf(page("a"), page("b"), page("c"))
        val viewModel = open()
        viewModel.onPageMove(page("a"), Move.FORWARD)
        assertEquals(listOf("b", "a", "c"), viewModel.state.value?.pages?.map(Page::id))
        assertEquals("a", viewModel.state.value?.selected?.id)
        viewModel.onPagePin(page("a"))
        assertEquals(listOf("a", "b", "c"), viewModel.state.value?.pages?.map(Page::id))
        assertEquals("a", viewModel.state.value?.selected?.id)
    }

    @Test
    fun `pages move only among pinned or among the others`() {
        val row = listOf(page("a").copy(isPinned = true), page("b"), page("c"))
        assertNull(row.moved("a", Move.BACK))
        assertNull(row.moved("a", Move.FORWARD))
        assertNull(row.moved("b", Move.BACK))
        assertEquals(listOf("a", "c", "b"), row.moved("b", Move.FORWARD))
        assertNull(row.moved("c", Move.FORWARD))
        assertNull(row.moved("gone", Move.FORWARD))
    }

    @Test
    fun `default title of the notebook follows the language`() = runTest {
        val viewModel = open()
        viewModel.onNotebookRename("My notes", "Fox's Notebook")
        assertEquals("My notes", viewModel.notebookTitle.value)
        viewModel.onNotebookRename("Fox's Notebook", "Fox's Notebook")
        assertNull(viewModel.notebookTitle.value)
    }

    @Test
    fun `day of a note`() {
        val today = LocalDate.of(2027, 1, 1)
        assertEquals(NoteDay.TODAY, noteDay(today, today))
        assertEquals(NoteDay.YESTERDAY, noteDay(LocalDate.of(2026, 12, 31), today))
        assertEquals(NoteDay.OTHER_YEAR, noteDay(LocalDate.of(2026, 12, 30), today))
        assertEquals(NoteDay.THIS_YEAR, noteDay(today, LocalDate.of(2027, 1, 3)))
    }

    private fun TestScope.open(): PagesViewModel {
        val viewModel = PagesViewModel(saved, pages, FakeNotes, pages, title)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private class FakeTitle : NotebookTitleRepository {
        override val title = MutableStateFlow<String?>(null)

        override fun setTitle(title: String?) {
            this.title.value = title
        }
    }

    private class FakePages :
        PageRepository,
        TrashRepository {
        private var deleted = emptyList<Page>()
        override val trash = emptyFlow<Trash>()

        override suspend fun deletePage(id: String) {
            deleted = deleted + pages.value.filter { it.id == id }
            pages.value = pages.value.filter { it.id != id }
        }

        override suspend fun restorePage(id: String) {
            pages.value = pages.value + deleted.filter { it.id == id }
        }

        override suspend fun deleteNote(id: String) = Unit

        override suspend fun restoreNote(id: String, toPageId: String) = Unit

        override suspend fun erase(before: Instant) = Unit

        override val pages = MutableStateFlow(emptyList<Page>())

        override suspend fun add(title: String, color: PageColor): Page =
            page(title).also { pages.value = pages.first() + it }

        override suspend fun addFirst(title: String, color: PageColor) {
            if (pages.value.isEmpty()) add(title, color)
        }

        override suspend fun edit(id: String, title: String, color: PageColor) = Unit

        override suspend fun setPinned(id: String, isPinned: Boolean) {
            val changed = pages.value.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
            pages.value = changed.sortedByDescending(Page::isPinned)
        }

        override suspend fun reorder(ids: List<String>) {
            pages.value = pages.value.sortedBy { ids.indexOf(it.id) }
        }
    }

    private object FakeNotes : NoteRepository {
        override fun notes(pageId: String): Flow<List<Note>> = flowOf(listOf(note(pageId, "note of $pageId")))

        override suspend fun find(id: String): Note? = null

        override suspend fun add(pageId: String, title: String, body: String): Note = note(pageId, title)

        override suspend fun edit(id: String, title: String, body: String) = Unit

        override suspend fun check(id: String, offset: Int, isChecked: Boolean) = Unit

        override suspend fun move(id: String, toPageId: String) = Unit
    }

    private companion object {
        fun page(id: String) = Page(id, id, PageColor.SAGE, false, Instant.EPOCH, Instant.EPOCH)

        fun note(pageId: String, title: String) =
            Note(title, pageId, title, "", null, null, Instant.EPOCH, Instant.EPOCH)
    }
}
