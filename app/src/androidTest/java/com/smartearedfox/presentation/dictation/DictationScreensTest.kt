package com.smartearedfox.presentation.dictation

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.R
import com.smartearedfox.domain.model.PageColor
import com.smartearedfox.domain.model.VoiceDraft
import com.smartearedfox.parser.Removed
import com.smartearedfox.presentation.pages.PagesContentTest.Companion.samplePage
import com.smartearedfox.presentation.theme.FoxTheme
import com.smartearedfox.speech.SpeechPhase
import com.smartearedfox.speech.SpeechState
import java.time.Instant
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DictationScreensTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clicks = mutableListOf<String>()

    @Test
    fun listeningFitsSmallScreenWithLargeText() {
        show(DpSize(320.dp, 640.dp), fontScale = 2f) { Listening(LONG, isLow = false) }
        checkListening()
    }

    @Test
    fun listeningFitsLowWindow() {
        show(DpSize(640.dp, 320.dp)) { Listening(LONG, isLow = true) }
        text(R.string.record_last_minute).performScrollTo().assertIsDisplayed()
        checkListening()
    }

    @Test
    fun finishingCannotBeStoppedAgain() {
        show(DpSize(320.dp, 640.dp)) { Listening(SpeechState(SpeechPhase.FINISHING, "milk"), isLow = false) }
        text(R.string.record_finish_hint).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.record_finish)).assertDoesNotExist()
    }

    @Test
    fun checkedTextCanBeChangedAndSaved() {
        val draft = sampleDraft()
        show(DpSize(320.dp, 640.dp), fontScale = 2f) { Checking(draft, isLow = false) }
        text(R.string.draft_save).assertIsDisplayed().performClick()
        text(R.string.draft_more).assertIsDisplayed().performClick()
        text(R.string.draft_delete).assertIsDisplayed().performClick()
        assertEquals(listOf("save", "more", "delete"), clicks)
        composeRule.onNode(hasSetTextAction() and hasText("Buy milk."))
            .performScrollTo().performTextReplacement("")
        text(R.string.draft_save).assertIsNotEnabled()
    }

    @Test
    fun removedWordsComeBack() {
        val draft = sampleDraft()
        show(DpSize(640.dp, 320.dp)) { Checking(draft, isLow = true) }
        text(R.string.draft_bring_back).performScrollTo().performClick()
        composeRule.runOnIdle { assertEquals("Um, buy milk.", draft.body.text.toString()) }
        text(R.string.draft_bring_back).assertDoesNotExist()
        text(R.string.draft_save).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun pageCanBeChanged() {
        val draft = sampleDraft()
        show(DpSize(320.dp, 640.dp)) { Checking(draft, isLow = false) }
        composeRule.onNodeWithText("Ideas", substring = true).assertHasClickAction().performClick()
        composeRule.onNodeWithText("Work").performClick()
        composeRule.onNodeWithText("Work", substring = true).assertTextContains("Work", substring = true)
        composeRule.runOnIdle { assertEquals("work", draft.pageId) }
    }

    private fun checkListening() {
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.record_finish),
        ).assertIsDisplayed().performClick()
        text(R.string.cancel).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("English", substring = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Русский").performClick()
        assertEquals(listOf("stop", "cancel", "ru"), clicks)
    }

    private fun text(id: Int) = composeRule.onNodeWithText(context.getString(id))

    @Composable
    private fun Listening(speech: SpeechState, isLow: Boolean) = ListeningScreen(
        speech = speech,
        pageTitle = "Ideas",
        language = "en",
        actions = ListeningActions(
            onStop = { clicks += "stop" },
            onCancel = { clicks += "cancel" },
            onLanguageSelect = { clicks += it },
        ),
        isLow = isLow,
    )

    @Composable
    private fun Checking(draft: OpenedDraft, isLow: Boolean) {
        val actions = CheckingActions(
            onSave = { clicks += "save" },
            onMore = { clicks += "more" },
            onDelete = { clicks += "delete" },
        )
        CheckingScreen(draft, PAGES, actions, isLow = isLow)
    }

    @OptIn(ExperimentalComposeUiApi::class)
    private fun show(size: DpSize, fontScale: Float = 1f, content: @Composable () -> Unit) = composeRule.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                // The system keyboard would slide in and move the buttons away from under a click.
                InterceptPlatformTextInput({ _, _ -> awaitCancellation() }) { FoxTheme(content = content) }
            }
        }
    }

    internal companion object {
        val PAGES = listOf(
            samplePage("ideas", "Ideas", isPinned = false, color = PageColor.LILAC),
            samplePage("work", "Work", isPinned = false, color = PageColor.SAGE),
        )
        val LONG =
            SpeechState(ready = "Ask the doctor about the tests. ".repeat(30).trim(), open = "And", seconds = 555)

        fun sampleDraft() = OpenedDraft(
            VoiceDraft("d", "ideas", "Um, buy milk.", "en", Instant.EPOCH),
            "ideas",
            "Buy milk.",
            Removed(listOf("um"), repeats = 1),
        )
    }
}
