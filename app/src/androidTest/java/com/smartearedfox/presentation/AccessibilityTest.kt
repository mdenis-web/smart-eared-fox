package com.smartearedfox.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import com.smartearedfox.presentation.theme.FoxTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Names, sizes of touch targets and contrast, checked by the Accessibility Test Framework. */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 34)
class AccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun welcomeLight() = check(isDark = false) { WelcomeScreen() }

    @Test
    fun welcomeDarkWithLargeText() = check(isDark = true, fontScale = 2f) { WelcomeScreen() }

    private fun check(isDark: Boolean, fontScale: Float = 1f, content: @Composable () -> Unit) {
        composeRule.enableAccessibilityChecks()
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(fontScale)) {
                FoxTheme(isDark, content)
            }
        }
        composeRule.onNode(isRoot()).tryPerformAccessibilityChecks()
    }
}
