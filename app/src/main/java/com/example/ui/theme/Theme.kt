package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = LightGold,
    secondary = AntiqueGold,
    tertiary = ChessGreen,
    background = DeepNavyDark,
    surface = DeepNavy,
    onPrimary = DeepNavyDark,
    onSecondary = Color.White,
    onBackground = OffWhite,
    onSurface = OffWhite,
    error = ChessRed
)

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    secondary = AntiqueGold,
    tertiary = ChessGreen,
    background = OffWhite,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = TextDark,
    onBackground = TextDark,
    onSurface = TextDark,
    error = ChessRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Force Light Premium theme by default for the Hackathon consistency
    dynamicColor: Boolean = false, // Turn off system-dynamic palette to retain ICA custom branding colors
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
