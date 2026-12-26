package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.wear.compose.material3.MaterialTheme
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PolyrhythmRings(polyrhythm: TwoLayerPolyrhythm, playback: PlaybackState?, modifier: Modifier = Modifier) {
    val position = rememberBarPosition(playback)
    val outerColor = MaterialTheme.colorScheme.primary
    val innerColor = MaterialTheme.colorScheme.outline
    val flashColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier) {
        val unit = size.minDimension / DIAMETER_IN_UNITS
        position.value?.let { barPosition ->
            drawLine(
                color = flashColor,
                start = pointAt(barPosition, unit * HAND_START),
                end = pointAt(barPosition, unit * HAND_END),
                strokeWidth = unit * 1.5f,
                cap = StrokeCap.Round,
            )
        }
        drawRing(polyrhythm.layer1, unit * OUTER_RADIUS, unit * 3.2f, position.value, outerColor, flashColor)
        drawRing(polyrhythm.layer2, unit * INNER_RADIUS, unit * 2.6f, position.value, innerColor, flashColor)
    }
}

private fun DrawScope.drawRing(beatCount: Int, radius: Float, beatRadius: Float, position: Double?, color: Color, flashColor: Color) {
    for (beat in 0 until beatCount) {
        val beatPosition = beat.toDouble() / beatCount
        val flash = if (position == null) 0.0 else 1 - (position - beatPosition).mod(1.0) / FLASH_LENGTH
        val strength = flash.coerceAtLeast(0.0).toFloat()
        drawCircle(
            color = lerp(color, flashColor, strength),
            radius = beatRadius * (1 + strength * 0.4f),
            center = pointAt(beatPosition, radius),
        )
    }
}

private fun DrawScope.pointAt(position: Double, radius: Float): Offset {
    val angle = 2 * PI * position - PI / 2
    return center + Offset((radius * cos(angle)).toFloat(), (radius * sin(angle)).toFloat())
}

private const val OUTER_RADIUS = 91f
private const val INNER_RADIUS = 82f
private const val HAND_START = 78f
private const val HAND_END = 95f
private const val FLASH_LENGTH = 0.08
