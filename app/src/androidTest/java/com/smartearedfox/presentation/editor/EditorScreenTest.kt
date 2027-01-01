package com.smartearedfox.presentation.editor

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isEditable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.R
import com.smartearedfox.presentation.theme.FoxTheme
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val note = OpenedNote("p", "Ideas")
    private val saved = mutableListOf<String>()
    private var isClosed = false

    @Test
    fun listContinuesAndEndsWithEnter() {
        show()
        button(R.string.format_checkbox).performScrollTo().performClick()
        body().performTextInput("milk")
        body().performTextInput("\n")
        assertEquals("- [ ] milk\n- [ ] ", note.body.text.toString())
        body().performTextInput("bread")
        body().performTextInput("\n")
        body().performTextInput("\n")
        body().performTextInput("8. a")
        body().performTextInput("\n")
        body().performTextInput("b")
        assertEquals("- [ ] milk\n- [ ] bread\n8. a\n9. b", note.body.text.toString())
    }

    @Test
    fun enterInPlainTextIsOnlyNewLine() {
        show()
        body().performTextInput("a")
        body().performTextInput("\n")
        body().performTextInput("b")
        assertEquals("a\nb", note.body.text.toString())
    }

    @Test
    fun textIsSavedWhileItIsWritten() {
        show()
        body().performTextInput("a")
        composeRule.waitUntil { saved.lastOrNull() == "a" }
        body().performTextInput("b")
        composeRule.waitUntil { saved.lastOrNull() == "ab" }
        assertTrue(!isClosed)
        composeRule.onNodeWithText(context.getString(R.string.done)).performClick()
        assertTrue(isClosed)
    }

    @Test
    fun undoReturnsTheText() {
        show()
        button(R.string.undo).assertIsNotEnabled()
        button(R.string.format_bold).performScrollTo().performClick()
        assertEquals("****", note.body.text.toString())
        button(R.string.undo).performScrollTo().performClick()
        assertEquals("", note.body.text.toString())
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun tabLeavesTheField() {
        show()
        body().assertIsFocused()
        button(R.string.note_title).performClick().assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        body().assertIsFocused().performKeyInput { pressKey(Key.Tab) }
        assertEquals("", note.body.text.toString())
        composeRule.onNode(isEditable() and hasContentDescription(context.getString(R.string.note_body)))
            .assertIsNotFocused()
    }

    @Test
    fun lowWindowHasAllButtons() {
        show(isLow = true)
        listOf(R.string.undo, R.string.format_checkbox, R.string.format_heading).forEach {
            button(it).performScrollTo()
        }
        composeRule.onNodeWithText(context.getString(R.string.done)).assertExists()
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun show(isLow: Boolean = false) = composeRule.setContent {
        // The system keyboard would slide in and move the buttons away from under a click.
        InterceptPlatformTextInput({ _, _ -> awaitCancellation() }) {
            FoxTheme {
                EditorScreen(note, { saved += note.body.text.toString() }, { isClosed = true }, {}, isLow = isLow)
            }
        }
    }

    private fun button(name: Int) = composeRule.onNodeWithContentDescription(context.getString(name))

    private fun body() = button(R.string.note_body)
}
