package com.smartearedfox.presentation.trash

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.R
import com.smartearedfox.domain.model.Deleted
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.Trash
import com.smartearedfox.presentation.pages.PagesContentTest.Companion.sampleNote
import com.smartearedfox.presentation.pages.PagesContentTest.Companion.samplePage
import com.smartearedfox.presentation.theme.FoxTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrashContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val restored = mutableListOf<String>()
    private val note = sampleNote("n", "", "- [ ] **milk**\n- [ ] bread")

    @Test
    fun noteReturnsToItsOwnPage() {
        show(listOf(samplePage(note.pageId, "Own"), samplePage("other", "Other")))
        restore("milk")
        assertEquals(listOf("n to ${note.pageId}"), restored)
    }

    @Test
    fun pageIsChosenWhenTheOwnOneIsDeleted() {
        show(listOf(samplePage("other", "Other")))
        restore("milk")
        assertEquals(emptyList<String>(), restored)
        composeRule.onNodeWithText("Other").performClick()
        assertEquals(listOf("n to other"), restored)
    }

    @Test
    fun withoutPagesTheScreenSaysWhatToDo() {
        show(emptyList())
        restore("milk")
        composeRule.onNodeWithText(context.getString(R.string.trash_no_pages)).assertIsDisplayed()
        assertEquals(emptyList<String>(), restored)
    }

    @Test
    fun pageIsRestored() {
        show(emptyList(), deletedPages = listOf(samplePage("p", "Books")))
        restore("Books")
        assertEquals(listOf("p"), restored)
    }

    @Test
    fun emptyTrashSaysSo() {
        show(emptyList(), notes = emptyList())
        composeRule.onNodeWithText(context.getString(R.string.trash_empty)).assertIsDisplayed()
    }

    private fun show(pages: List<Page>, deletedPages: List<Page> = emptyList(), notes: List<Note> = listOf(note)) {
        val trash = Trash(deletedPages.map { Deleted(it, Instant.EPOCH) }, notes.map { Deleted(it, Instant.EPOCH) })
        composeRule.setContent {
            FoxTheme {
                TrashContent(TrashState(trash, pages), {}, restored::add, { id, page -> restored += "$id to $page" })
            }
        }
    }

    private fun restore(name: String) =
        composeRule.onNodeWithContentDescription(context.getString(R.string.trash_restore_name, name)).performClick()
}
