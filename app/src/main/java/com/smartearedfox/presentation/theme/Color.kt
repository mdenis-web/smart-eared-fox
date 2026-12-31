package com.smartearedfox.presentation.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** White on it has a contrast of only 3:1, so the text on it is dark. */
internal val BrandOrange = Color(0xFFE8752A)
private val OnBrandOrange = Color(0xFF2A1405)

/** Primary is for text, icons and focus. The brand orange of main buttons is the primary container. */
val LightFoxScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFA8490C),
    onPrimary = Color.White,
    primaryContainer = BrandOrange,
    onPrimaryContainer = OnBrandOrange,
    background = Color(0xFFF7F4EE),
    onBackground = Color(0xFF2A2622),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF2A2622),
    surfaceContainerLowest = Color(0xFFFFFDF8),
    surfaceContainerLow = Color(0xFFFFFDF8),
    surfaceContainer = Color(0xFFFFFDF8),
    surfaceContainerHigh = Color(0xFFFFFDF8),
    surfaceContainerHighest = Color(0xFFEFE9DD),
    surfaceVariant = Color(0xFFEFE9DD),
    onSurfaceVariant = Color(0xFF6B6259),
    outline = Color(0xFF8C8172),
    outlineVariant = Color(0xFFE3DBCD),
    error = Color(0xFFA8402F),
    onError = Color.White,
    inverseSurface = Color(0xFF2A2622),
    inverseOnSurface = Color(0xFFFFFDF8),
    inversePrimary = Color(0xFFF08A45),
)

val DarkFoxScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF08A45),
    onPrimary = OnBrandOrange,
    primaryContainer = BrandOrange,
    onPrimaryContainer = OnBrandOrange,
    background = Color(0xFF1E1F22),
    onBackground = Color(0xFFDFE1E5),
    surface = Color(0xFF2B2D30),
    onSurface = Color(0xFFDFE1E5),
    surfaceContainerLowest = Color(0xFF2B2D30),
    surfaceContainerLow = Color(0xFF2B2D30),
    surfaceContainer = Color(0xFF2B2D30),
    surfaceContainerHigh = Color(0xFF2B2D30),
    surfaceContainerHighest = Color(0xFF35373B),
    surfaceVariant = Color(0xFF35373B),
    onSurfaceVariant = Color(0xFFA6A9B1),
    outline = Color(0xFF858992),
    outlineVariant = Color(0xFF3C3F45),
    error = Color(0xFFF08375),
    onError = Color(0xFF2A1405),
    inverseSurface = Color(0xFFDFE1E5),
    inverseOnSurface = Color(0xFF2A2622),
    inversePrimary = Color(0xFF9A420A),
)
