package com.smartearedfox

import android.app.UiAutomation
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.presentation.components.isLargeScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val TIMEOUT_MS = 15_000L

/** Turns a real phone. Large screens ignore the setting, so there is nothing to check on them. */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Before
    fun startUpright() {
        assumeFalse(instrumentation.targetContext.resources.configuration.isLargeScreen())
        turn(UiAutomation.ROTATION_FREEZE_0, Configuration.ORIENTATION_PORTRAIT)
        passFirstStart()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.tab_settings)).performClick()
    }

    @After
    fun restore() {
        composeRule.runOnUiThread { composeRule.activity.appearance.setUpright(false) }
        instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_0)
        instrumentation.uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
    }

    @Test
    fun openTabStaysAfterTurning() {
        listOf(UiAutomation.ROTATION_FREEZE_90, UiAutomation.ROTATION_FREEZE_270).forEach { rotation ->
            turn(rotation, Configuration.ORIENTATION_LANDSCAPE)
            upright().performScrollTo().assertIsOff()
        }
    }

    @Test
    fun screenStaysUprightWhileTheSettingIsOn() {
        turn(UiAutomation.ROTATION_FREEZE_90, Configuration.ORIENTATION_LANDSCAPE)
        upright().performScrollTo().performClick()
        waitFor(Configuration.ORIENTATION_PORTRAIT)
        upright().assertIsOn()
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, composeRule.activity.requestedOrientation)
        upright().performClick()
        // While the rotation is frozen, the system remembers the upright position, so the phone is turned again.
        turn(UiAutomation.ROTATION_FREEZE_90, Configuration.ORIENTATION_LANDSCAPE)
    }

    /** Nothing but the first screen is there until the documents are accepted. */
    private fun passFirstStart() {
        if (composeRule.activity.terms.isAccepted.value) return
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.tab_settings)).assertDoesNotExist()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.start_accept)).performClick()
        composeRule.waitForIdle()
    }

    private fun turn(rotation: Int, orientation: Int) {
        instrumentation.uiAutomation.setRotation(rotation)
        waitFor(orientation)
    }

    private fun waitFor(orientation: Int) {
        composeRule.waitUntil(TIMEOUT_MS) { composeRule.activity.resources.configuration.orientation == orientation }
        composeRule.waitForIdle()
    }

    private fun upright() =
        composeRule.onNode(isToggleable() and hasText(composeRule.activity.getString(R.string.settings_upright)))
}
