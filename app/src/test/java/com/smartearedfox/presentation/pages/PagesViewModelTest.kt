package com.smartearedfox.presentation.pages

import androidx.lifecycle.SavedStateHandle
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.repository.NoteRepository
import com.smartearedfox.domain.repository.PageRepository
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
    fun `day of a note`() {
        val today = LocalDate.of(2027, 1, 1)
        assertEquals(NoteDay.TODAY, noteDay(today, today))
        assertEquals(NoteDay.YESTERDAY, noteDay(LocalDate.of(2026, 12, 31), today))
        assertEquals(NoteDay.OTHER_YEAR, noteDay(LocalDate.of(2026, 12, 30), today))
        assertEquals(NoteDay.THIS_YEAR, noteDay(today, LocalDate.of(2027, 1, 3)))
    }

    private fun TestScope.open(): PagesViewModel {
        val viewModel = PagesViewModel(saved, pages, FakeNotes)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        return viewModel
    }

    private class FakePages : PageRepository {
        override val pages = MutableStateFlow(emptyList<Page>())

        override suspend fun add(title: String, color: PageColor): Page =
            page(title).also { pages.value = pages.first() + it }

        override suspend fun addFirst(title: String, color: PageColor) {
            if (pages.value.isEmpty()) add(title, color)
        }

        override suspend fun edit(id: String, title: String, color: PageColor) = Unit

        override suspend fun setPinned(id: String, isPinned: Boolean) = Unit

        override suspend fun reorder(ids: List<String>) = Unit
    }

    private object FakeNotes : NoteRepository {
        override fun notes(pageId: String): Flow<List<Note>> = flowOf(listOf(note(pageId, "note of $pageId")))

        override suspend fun find(id: String): Note? = null

        override suspend fun add(pageId: String, title: String, body: String): Note = note(pageId, title)

        override suspend fun edit(id: String, title: String, body: String) = Unit

        override suspend fun move(id: String, toPageId: String) = Unit
    }

    private companion object {
        fun page(id: String) = Page(id, id, PageColor.SAGE, false, Instant.EPOCH, Instant.EPOCH)

        fun note(pageId: String, title: String) =
            Note(title, pageId, title, "", null, null, Instant.EPOCH, Instant.EPOCH)
    }
}
