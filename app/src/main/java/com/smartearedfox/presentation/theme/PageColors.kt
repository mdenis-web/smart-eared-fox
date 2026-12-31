package com.smartearedfox.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.smartearedfox.domain.model.PageColor

/** Colors of page tabs. The text is the same on all of them. */
@Immutable
class PageColors(
    val text: Color,
    private val amber: Color,
    private val sage: Color,
    private val orange: Color,
    private val lilac: Color,
    private val sand: Color,
) {
    operator fun get(color: PageColor): Color = when (color) {
        PageColor.AMBER -> amber
        PageColor.SAGE -> sage
        PageColor.ORANGE -> orange
        PageColor.LILAC -> lilac
        PageColor.SAND -> sand
    }
}

val LightPageColors = PageColors(
    text = Color(0xFF2A1F12),
    amber = Color(0xFFE7B26A),
    sage = Color(0xFF9FB8A8),
    orange = BrandOrange,
    lilac = Color(0xFFB7A6D6),
    sand = Color(0xFFD9C7B8),
)

val DarkPageColors = PageColors(
    text = Color(0xFF1A130B),
    amber = Color(0xFFC29555),
    sage = Color(0xFF84998C),
    orange = BrandOrange,
    lilac = Color(0xFF988AB3),
    sand = Color(0xFFB3A498),
)

val LocalPageColors = staticCompositionLocalOf { LightPageColors }

@Composable
@ReadOnlyComposable
fun tabColor(color: PageColor): Color = LocalPageColors.current[color]

@Composable
@ReadOnlyComposable
fun onTabColor(): Color = LocalPageColors.current.text
