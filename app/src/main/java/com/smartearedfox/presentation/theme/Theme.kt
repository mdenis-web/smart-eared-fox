package com.smartearedfox.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** Light or dark, following the system setting. */
@Composable
fun FoxTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    // Without the ring keyboard focus is almost invisible.
    CompositionLocalProvider(
        LocalRippleThemeConfiguration provides RippleDefaults.InsetFocusRingThemeConfiguration,
        LocalPageColors provides if (darkTheme) DarkPageColors else LightPageColors,
    ) {
        MaterialTheme(colorScheme = if (darkTheme) DarkFoxScheme else LightFoxScheme, content = content)
    }
}
