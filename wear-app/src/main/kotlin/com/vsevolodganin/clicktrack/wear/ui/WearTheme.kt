package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

@Composable
fun WearTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = WearColorScheme, content = content)
}

private val BloodRed = Color(0xFFA53030)
private val BrightRed = Color(0xFFE86A64)
private val BoneWhite = Color(0xFFEFEEEE)
private val DarkRed = Color(0xFF4A1715)

private val WearColorScheme = ColorScheme(
    primary = BloodRed,
    primaryDim = BloodRed,
    primaryContainer = DarkRed,
    onPrimary = BoneWhite,
    onPrimaryContainer = BoneWhite,
    secondary = BrightRed,
    secondaryDim = BrightRed,
    secondaryContainer = DarkRed,
    onSecondary = Color.Black,
    onSecondaryContainer = BoneWhite,
    surfaceContainerLow = Color(0xFF1B1A1A),
    surfaceContainer = Color(0xFF2A2828),
    surfaceContainerHigh = Color(0xFF383535),
    onSurface = BoneWhite,
    onSurfaceVariant = Color(0xFFBDB9B9),
    outline = Color(0xFF8A8585),
    outlineVariant = Color(0xFF4A4646),
    background = Color.Black,
    onBackground = BoneWhite,
)
