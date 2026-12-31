package com.smartearedfox.presentation.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

private val LOW_SCREEN = 480.dp
private const val LARGE_SCREEN_DP = 600

/** True on a phone on its side, where the bar must leave the height for the text. The keyboard does not count. */
@Composable
@ReadOnlyComposable
fun isLowScreen(): Boolean = LocalWindowInfo.current.containerDpSize.height < LOW_SCREEN

/**
 * True on a tablet and an unfolded phone, however they are held.
 * The app always turns there: both sides are long enough, and Android 16 and newer ignore a fixed orientation.
 */
fun Configuration.isLargeScreen(): Boolean = smallestScreenWidthDp >= LARGE_SCREEN_DP

/** The system bars and the camera cutout. */
val WindowInsets.Companion.screenEdges: WindowInsets
    @Composable get() = systemBars.union(displayCutout)
