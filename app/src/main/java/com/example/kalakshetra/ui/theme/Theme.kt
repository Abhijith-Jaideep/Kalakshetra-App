package com.example.kalakshetra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KalakshetraColorScheme = darkColorScheme(
    primary = PrimaryGold,
    onPrimary = PureBlack,

    secondary = SecondaryGold,
    onSecondary = PureBlack,

    tertiary = MutedGold,
    onTertiary = PureBlack,

    background = PureBlack,
    onBackground = SecondaryGold,

    surface = DarkCharcoal,
    onSurface = SecondaryGold,

    surfaceVariant = DarkCharcoal,
    onSurfaceVariant = MutedGold,

    outline = GoldBorder,

    error = ErrorRed,
    onError = PureBlack
)

@Composable
fun KalakshetraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KalakshetraColorScheme,
        typography = Typography,
        content = content
    )
}