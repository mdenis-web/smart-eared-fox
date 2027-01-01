package com.smartearedfox.presentation.pages

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.R
import com.smartearedfox.domain.model.Note
import com.smartearedfox.domain.model.Page
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.presentation.theme.FoxTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PagesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val pages = List(10) { samplePage("p$it", "Page $it", isPinned = it == 0) }
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clicks = mutableListOf<String>()
    private var state by mutableStateOf(PagesState(pages, pages[0], emptyList()))

    @Test
    fun emptyPageSaysSo() {
        show()
        composeRule.onNodeWithText(context.getString(R.string.page_empty)).assertIsDisplayed()
    }

    @Test
    fun selectedTabIsScrolledIntoView() {
        show()
        state = state.copy(selected = pages[9])
        composeRule.onNode(isTab("Page 9")).assertIsDisplayed().assertIsSelected()
        state = state.copy(selected = pages[0])
        composeRule.onNode(isTab("Page 0")).assertIsDisplayed().assertIsSelected()
    }

    @Test
    fun everyTabIsLargeEnoughToTouch() {
        show(fontScale = 2f)
        listOf("Page 0", "Page 1").forEach { title ->
            val bounds = composeRule.onNode(isTab(title)).getBoundsInRoot()
            assertTrue("$bounds", bounds.height >= 48.dp && bounds.width >= 48.dp)
        }
        composeRule.onNode(isTab("Page 1")).performClick().assertIsSelected()
    }

    @Test
    fun checkboxIsMarkedInTheFeed() {
        state = state.copy(notes = listOf(sampleNote("n", "Shop", "**Today**\n\n- [ ] milk\n- [x] bread")))
        show(fontScale = 2f)
        composeRule.onNodeWithText("bread").assertIsOn()
        val milk = composeRule.onNodeWithText("milk").assertIsOff()
        assertTrue(milk.getBoundsInRoot().height >= 48.dp)
        milk.performClick()
        assertEquals(listOf("n 13 true"), clicks)
    }

    @Test
    fun menuOffersOnlyPossibleMoves() {
        state = state.copy(selected = pages[1])
        show(fontScale = 2f)
        openMenu()
        // The page before it is pinned.
        composeRule.onNodeWithText(context.getString(R.string.page_move_back)).assertDoesNotExist()
        composeRule.onNodeWithText(context.getString(R.string.page_move_forward)).performClick()
        openMenu()
        composeRule.onNodeWithText(context.getString(R.string.page_delete)).performScrollTo().performClick()
        assertEquals(listOf("p1 FORWARD", "delete p1"), clicks)
    }

    @Test
    fun pageIsAddedFromTheEndOfTheRow() {
        show()
        val add = hasContentDescription(context.getString(R.string.page_add))
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(add)
        composeRule.onNode(add).performClick()
        assertEquals(listOf("add"), clicks)
    }

    @Test
    fun dialogSavesTheTitleAndColor() {
        val restoration = StateRestorationTester(composeRule)
        val saved = mutableListOf<Pair<String, PageColor>>()
        restoration.setContent {
            FoxTheme { PageDialog("New", "", PageColor.AMBER, { title, color -> saved += title to color }, {}) }
        }
        val save = composeRule.onNodeWithText(context.getString(R.string.save))
        save.assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextInput("  Books ")
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.color_lilac),
        ).performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.onNodeWithText(context.getString(R.string.save)).performClick()
        assertEquals(listOf("Books" to PageColor.LILAC), saved)
    }

    @Test
    fun lowWindowKeepsTheHeadingOnTheField() {
        composeRule.setContent {
            FoxTheme { PageDialog("New", "Books", PageColor.AMBER, { _, _ -> }, {}, isLow = true) }
        }
        composeRule.onNode(hasSetTextAction() and hasText("New")).assertIsDisplayed()
    }

    private fun openMenu() =
        composeRule.onNodeWithContentDescription(context.getString(R.string.page_actions)).performClick()

    @Test
    fun lastNoteIsClearOfTheBar() {
        state = state.copy(notes = List(30) { sampleNote("n$it", "Note $it", "text") })
        show()
        composeRule.onAllNodes(hasScrollToIndexAction()).onLast().performScrollToNode(hasText("Note 29"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Note 29").assertIsDisplayed()
        assertTrue(composeRule.onNodeWithText("Note 29").getBoundsInRoot().bottom <= SIZE.height - BAR)
    }

    @Test
    fun restOfLongNoteIsShownWhenAsked() {
        val text = "a\n\n".repeat(SHOWN_LENGTH / 3) + "the end"
        state = state.copy(notes = listOf(sampleNote("n", "Note", text)))
        show()
        val more = context.getString(R.string.show_more)
        composeRule.onNodeWithText("the end").assertDoesNotExist()
        composeRule.onNodeWithText(more).performScrollTo().performClick()
        composeRule.onNodeWithText("the end").assertExists()
        composeRule.onNodeWithText(more).assertDoesNotExist()
    }

    private fun show(fontScale: Float = 1f) = composeRule.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(SIZE)) {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) { Content() }
        }
    }

    @Composable
    private fun Content() = FoxTheme {
        PagesContent(
            state = state,
            notebookTitle = "Notebook",
            actions = PagesActions(
                onSelect = { id -> state = state.copy(selected = pages.first { it.id == id }) },
                onAdd = { clicks += "add" },
                onCheck = { note, offset, isChecked -> clicks += "${note.id} $offset $isChecked" },
                onMove = { page, move -> clicks += "${page.id} $move" },
                onDelete = { page -> clicks += "delete ${page.id}" },
            ),
            contentPadding = PaddingValues(bottom = BAR),
            isLow = false,
        )
    }

    private fun isTab(title: String) =
        hasText(title) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    companion object {
        private val SIZE = DpSize(320.dp, 560.dp)
        private val BAR = 90.dp

        fun samplePage(id: String, title: String, isPinned: Boolean = false, color: PageColor = PageColor.AMBER) =
            Page(id, title, color, isPinned, Instant.EPOCH, Instant.EPOCH)

        fun sampleNote(id: String, title: String, body: String) =
            Note(id, "p0", title, body, null, null, Instant.now(), Instant.now())
    }
}
