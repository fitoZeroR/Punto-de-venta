package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDark,
    onPrimary = DarkBackground,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = SecondaryDark,
    onSecondary = DarkBackground,
    tertiary = SlateTertiary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnBackground,
    error = AlertRed
)

private val LightColorScheme = lightColorScheme(
    primary = SlatePrimary,
    onPrimary = LightSurface,
    primaryContainer = ColorHex(0xFFD1FAE5), // soft emerald container
    onPrimaryContainer = SlatePrimary,
    secondary = SlateSecondary,
    onSecondary = LightSurface,
    tertiary = SlateTertiary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnBackground,
    error = AlertRed
)

// Helper to write hex colors clearly
private fun ColorHex(color: Long): androidx.compose.ui.graphics.Color {
    return androidx.compose.ui.graphics.Color(color)
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // We default to intentional custom color schemes to avoid purple/cyan random dynamic variations!
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
