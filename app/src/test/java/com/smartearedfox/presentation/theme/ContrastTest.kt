package com.smartearedfox.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.smartearedfox.domain.model.PageColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TEXT = 4.5f
private const val CONTROL = 3f

/** The limits are from WCAG 2.2, level AA. */
class ContrastTest {
    @Test
    fun `light theme is easy to read`() = check(LightFoxScheme)

    @Test
    fun `dark theme is easy to read`() = check(DarkFoxScheme)

    @Test
    fun `page tabs are easy to read`() = listOf(LightPageColors, DarkPageColors).forEach { colors ->
        PageColor.entries.forEach { assertContrast("text on $it", colors.text, colors[it], TEXT) }
    }

    /** Material fills a color that is not set with its own lilac one. */
    @Test
    fun `menus and dialogs have the colors of the app`() = listOf(LightFoxScheme, DarkFoxScheme).forEach {
        assertEquals(it.surface, it.surfaceContainerLowest)
        assertEquals(it.surface, it.surfaceContainerLow)
        assertEquals(it.surface, it.surfaceContainer)
        assertEquals(it.surface, it.surfaceContainerHigh)
        assertEquals(it.surfaceVariant, it.surfaceContainerHighest)
    }

    private fun check(scheme: ColorScheme) {
        val backgrounds = mapOf(
            "background" to scheme.background,
            "surface" to scheme.surface,
            "surfaceVariant" to scheme.surfaceVariant,
            "menu" to scheme.surfaceContainer,
            "dialog" to scheme.surfaceContainerHigh,
        )
        backgrounds.forEach { (name, background) ->
            assertContrast("text on $name", scheme.onSurface, background, TEXT)
            assertContrast("details on $name", scheme.onSurfaceVariant, background, TEXT)
            assertContrast("accent on $name", scheme.primary, background, TEXT)
            assertContrast("error on $name", scheme.error, background, TEXT)
            assertContrast("border on $name", scheme.outline, background, CONTROL)
        }
        assertContrast("text on accent", scheme.onPrimary, scheme.primary, TEXT)
        assertContrast("text on a main button", scheme.onPrimaryContainer, scheme.primaryContainer, TEXT)
        assertContrast("text of a message", scheme.inverseOnSurface, scheme.inverseSurface, TEXT)
        assertContrast("button of a message", scheme.inversePrimary, scheme.inverseSurface, TEXT)
        assertContrast("text on error", scheme.onError, scheme.error, TEXT)
    }

    private fun assertContrast(name: String, front: Color, back: Color, limit: Float) {
        val (dark, light) = listOf(front.luminance(), back.luminance()).sorted()
        val contrast = (light + 0.05f) / (dark + 0.05f)
        assertTrue("$name: $contrast is less than $limit", contrast >= limit)
    }
}
