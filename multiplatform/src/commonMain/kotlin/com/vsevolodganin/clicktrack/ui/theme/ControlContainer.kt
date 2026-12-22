package com.vsevolodganin.clicktrack.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val ColorScheme.controlContainer: Color get() = onSurface.copy(alpha = if (onSurface.luminance() < 0.5f) 0.09f else 0.066f)
