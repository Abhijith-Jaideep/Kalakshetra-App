package com.example.kalakshetra.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    background = DarkBackground,
    surface = DarkSurface,

    primary = PrimaryGold,
    secondary = SecondaryGold,
    tertiary = MutedGold,

    outline = DarkOutline,

    onPrimary = BlackText,
    onSecondary = BlackText,
    onBackground = PrimaryGold,
    onSurface = PrimaryGold
)

private val LightColorScheme = lightColorScheme(
    background = LightBackground,
    surface = LightSurface,

    primary = LightPrimary,
    secondary = LightSecondary,
    tertiary = LightMuted,

    outline = LightOutline,

    onPrimary = WhiteText,
    onSecondary = WhiteText,
    onBackground = BlackText,
    onSurface = BlackText
)

@Composable
fun KalakshetraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}