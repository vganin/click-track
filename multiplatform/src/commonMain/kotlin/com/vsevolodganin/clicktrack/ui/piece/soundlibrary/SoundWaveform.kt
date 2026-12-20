package com.vsevolodganin.clicktrack.ui.piece.soundlibrary

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

@Composable
fun SoundWaveform(peaks: List<Float>, volume: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val centerY = size.height / 2
        val strokeWidth = 2.dp.toPx()
        if (peaks.isEmpty()) {
            drawLine(
                color = color.copy(alpha = 0.4f),
                start = Offset(0f, centerY),
                end = Offset(size.width, centerY),
                strokeWidth = strokeWidth,
            )
            return@Canvas
        }
        val step = size.width / peaks.size
        peaks.forEachIndexed { index, peak ->
            val x = step * index + step / 2
            val halfHeight = maxOf(strokeWidth / 2, peak * volume.coerceIn(0f, 1f) * centerY)
            drawLine(
                color = color,
                start = Offset(x, centerY - halfHeight),
                end = Offset(x, centerY + halfHeight),
                strokeWidth = minOf(strokeWidth, step * 0.7f),
                cap = StrokeCap.Round,
            )
        }
    }
}
