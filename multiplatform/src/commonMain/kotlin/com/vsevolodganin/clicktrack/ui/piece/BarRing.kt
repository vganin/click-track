package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.CueBars
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min

@Composable
fun BarRing(bars: () -> CueBars, isActive: Boolean, modifier: Modifier = Modifier) {
    val idleColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val playedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val currentColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val currentBars = bars()
        val segmentCount = min(currentBars.count, MAX_SEGMENTS)
        val progress = (currentBars.position / currentBars.count).coerceIn(0.0, 1.0).toFloat() * segmentCount
        val currentSegment = floor(progress).toInt()

        val strokeWidth = size.minDimension / 8
        val segmentAngle = 360f / segmentCount
        val gapAngle = if (segmentCount > 1) min(MAX_GAP_ANGLE, segmentAngle / 5) else 0f
        val sweep = segmentAngle - gapAngle

        fun drawSegment(index: Int, fraction: Float, color: Color) = drawArc(
            color = color,
            startAngle = -90f + index * segmentAngle + gapAngle / 2,
            sweepAngle = sweep * fraction,
            useCenter = false,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            style = Stroke(strokeWidth),
        )

        for (index in 0 until segmentCount) {
            val isPlayed = isActive && index < currentSegment
            drawSegment(index = index, fraction = 1f, color = if (isPlayed) playedColor else idleColor)
        }
        if (isActive && currentSegment < segmentCount) {
            drawSegment(index = currentSegment, fraction = progress - currentSegment, color = currentColor)
        }
    }
}

private const val MAX_SEGMENTS = 64
private const val MAX_GAP_ANGLE = (0.035 * 180 / PI).toFloat()

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BarRing(
        bars = { CueBars(position = 5.4, count = 33) },
        isActive = true,
        modifier = Modifier.size(208.dp),
    )
}
