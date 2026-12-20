package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

fun Modifier.brandGlow(): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            colorStops = arrayOf(0f to BrandGlowCenter, 0.45f to BrandGlowMiddle, 1f to BrandGlowEdge),
            center = Offset(size.width / 2, size.height * 1.05f),
            radius = size.width * 0.75f,
        ),
    )
}

val BrandGlowText = Color(0xFFEFEEEE)
val BrandGlowSubtext = Color(0xFFC9C2C2)

private val BrandGlowCenter = Color(0xFF5A1210)
private val BrandGlowMiddle = Color(0xFF1E0808)
private val BrandGlowEdge = Color(0xFF060404)
