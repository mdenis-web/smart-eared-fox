package com.smartearedfox.presentation.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.smartearedfox.R
import com.smartearedfox.presentation.theme.FoxTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on every version of Android, unlike the accessibility checks. */
@RunWith(AndroidJUnit4::class)
class MainLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val clicks = mutableListOf<String>()

    private val pages get() = composeRule.onNodeWithText(context.getString(R.string.tab_pages))
    private val settings get() = composeRule.onNodeWithText(context.getString(R.string.tab_settings))
    private val mic get() = composeRule.onNodeWithContentDescription(context.getString(R.string.record))
    private val content get() = composeRule.onNodeWithTag("content")

    @Test
    fun barIsUnderTheContent() {
        show(DpSize(320.dp, 640.dp))
        checkBar()
        assertTrue(content.getBoundsInRoot().bottom <= mic.getBoundsInRoot().top)
        assertTrue(pages.getBoundsInRoot().right <= mic.getBoundsInRoot().left)
        assertTrue(mic.getBoundsInRoot().right <= settings.getBoundsInRoot().left)
    }

    @Test
    fun barFitsLargeText() {
        show(DpSize(320.dp, 640.dp), fontScale = 2f)
        checkBar()
    }

    @Test
    fun barIsAtTheSideOfLowWindow() {
        show(DpSize(640.dp, 320.dp), isLow = true)
        checkBar()
        assertTrue(mic.getBoundsInRoot().right <= content.getBoundsInRoot().left)
        assertTrue(pages.getBoundsInRoot().bottom <= mic.getBoundsInRoot().top)
        assertTrue(mic.getBoundsInRoot().bottom <= settings.getBoundsInRoot().top)
    }

    @Test
    fun sideBarFitsLargeText() {
        show(DpSize(320.dp, 320.dp), isLow = true, fontScale = 2f)
        checkBar()
        assertTrue(content.getBoundsInRoot().width >= 160.dp)
    }

    private fun show(size: DpSize, isLow: Boolean = false, fontScale: Float = 1f) = composeRule.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                FoxTheme {
                    MainLayout(Tab.PAGES, { clicks += it.name }, { clicks += "mic" }, isLow = isLow) { padding ->
                        Box(Modifier.padding(padding).fillMaxSize().testTag("content"))
                    }
                }
            }
        }
    }

    private fun checkBar() {
        pages.assertIsDisplayed().assertIsSelected()
        assertEquals(72f, mic.getBoundsInRoot().height.value, 1f)
        listOf(pages, settings).map { it.getBoundsInRoot() }.forEach { bounds ->
            assertTrue("$bounds", bounds.width >= 48.dp && bounds.height >= 48.dp)
        }
        settings.performClick()
        mic.performClick()
        assertEquals(listOf(Tab.SETTINGS.name, "mic"), clicks)
    }
}
