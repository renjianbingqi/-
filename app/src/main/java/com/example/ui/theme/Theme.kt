package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WhoopDarkColorScheme = darkColorScheme(
    primary = WhoopRecoveryHigh,          // Primary accent (Athletic Neon)
    secondary = WhoopStrain,              // Blue accent
    tertiary = WhoopSleep,                // Purple accent
    background = WhoopBackground,         // Dark Canvas
    surface = WhoopSurface,               // Card container
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    surfaceVariant = WhoopSurfaceElevated,
    outline = WhoopBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force Dark theme for the elegant WHOOP sports experience
    dynamicColor: Boolean = false, // Disable system dynamic color to enforce our athletic brand guidelines
    content: @Composable () -> Unit
) {
    // We enforce our signature dark theme for the high-end hardware tracker feeling
    val colorScheme = WhoopDarkColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
