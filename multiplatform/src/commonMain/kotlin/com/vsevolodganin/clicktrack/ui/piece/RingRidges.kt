package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.vsevolodganin.clicktrack.utils.compose.toRadians
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal const val RING_WIDTH_FRACTION = 0.125f

internal fun DrawScope.drawRingRidges(color: Color, rotation: Float, touchAngle: Float, touchLevel: Float) {
    val ringWidth = size.minDimension * RING_WIDTH_FRACTION
    val radius = (size.minDimension - ringWidth) / 2

    for (index in 0 until RIDGE_COUNT) {
        val angle = rotation + index * 360f / RIDGE_COUNT
        val light = touchLevel * (1f - angleDistance(angle, touchAngle) / LIGHT_ANGLE).coerceAtLeast(0f)
        val halfLength = ringWidth * (0.32f + 0.12f * light)
        val direction = Offset(x = sin(angle.toRadians()), y = -cos(angle.toRadians()))
        drawLine(
            color = color.copy(alpha = 0.34f + 0.6f * light),
            start = center + direction * (radius - halfLength),
            end = center + direction * (radius + halfLength),
            strokeWidth = ringWidth * (0.08f + 0.04f * light),
        )
    }
}

internal fun angleDistance(first: Float, second: Float): Float = abs((first - second).mod(360f).let { if (it > 180f) it - 360f else it })

private const val RIDGE_COUNT = 72
private const val LIGHT_ANGLE = 40f
