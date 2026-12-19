package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.list.ClickTrackSummary
import com.vsevolodganin.clicktrack.model.BeatsPerMinute

@Composable
fun TempoStaircase(
    summary: ClickTrackSummary,
    baseColor: Color,
    playedColor: Color,
    modifier: Modifier = Modifier,
    playedFraction: () -> Float? = { null },
) {
    Canvas(modifier = modifier) {
        val segments = summary.segments
        val totalMillis = summary.duration.inWholeMilliseconds.toFloat()
        if (segments.isEmpty() || totalMillis <= 0f) return@Canvas

        val preferredGap = 2.dp.toPx()
        val gap = if (preferredGap * 3 * segments.size > size.width) 0f else preferredGap
        val usableWidth = size.width - gap * (segments.size - 1)
        val cornerRadius = CornerRadius(3.dp.toPx())

        var x = 0f
        val bars = segments.map { segment ->
            val width = usableWidth * segment.duration.inWholeMilliseconds / totalMillis
            val height = size.height * segment.bpm.heightFraction()
            (Offset(x, size.height - height) to Size(width, height)).also { x += width + gap }
        }

        for ((topLeft, barSize) in bars) {
            drawRoundRect(color = baseColor, topLeft = topLeft, size = barSize, cornerRadius = cornerRadius)
        }

        val fraction = playedFraction() ?: return@Canvas
        if (fraction <= 0f) return@Canvas
        clipRect(right = size.width * fraction) {
            for ((topLeft, barSize) in bars) {
                drawRoundRect(color = playedColor, topLeft = topLeft, size = barSize, cornerRadius = cornerRadius)
            }
        }
    }
}

private fun BeatsPerMinute.heightFraction(): Float {
    val normalized = ((value - LOWEST_DRAWN_BPM) / (HIGHEST_DRAWN_BPM - LOWEST_DRAWN_BPM)).coerceIn(0f, 1f)
    return MIN_HEIGHT_FRACTION + (1f - MIN_HEIGHT_FRACTION) * normalized
}

private const val LOWEST_DRAWN_BPM = 40f
private const val HIGHEST_DRAWN_BPM = 200f
private const val MIN_HEIGHT_FRACTION = 0.16f
