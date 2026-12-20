package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class TempoMapSegment(
    val duration: Duration,
    val bpm: BeatsPerMinute,
)

object TempoMapDefaults {
    @Composable
    fun baseColor(): Color {
        val scheme = MaterialTheme.colorScheme
        val isDark = scheme.background.luminance() < 0.5f
        return scheme.onSurface.copy(alpha = if (isDark) 0.2f else 0.14f)
    }

    @Composable
    fun playedColor(): Color = MaterialTheme.colorScheme.primary
}

@Composable
fun TempoMap(
    segments: List<TempoMapSegment>,
    modifier: Modifier = Modifier,
    baseColor: Color = TempoMapDefaults.baseColor(),
    playedColor: Color = TempoMapDefaults.playedColor(),
    playedFraction: () -> Float? = { null },
) {
    Canvas(modifier = modifier) {
        val totalMillis = segments.sumOf { it.duration.inWholeMilliseconds }.toFloat()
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

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    val ramp = listOf(80, 100, 120, 140, 160).map { TempoMapSegment(60.seconds, it.bpm) }
    val intervals = List(6) { TempoMapSegment(30.seconds, if (it % 2 == 0) 120.bpm else 160.bpm) }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        TempoMap(segments = ramp, modifier = Modifier.fillMaxWidth().height(36.dp))
        TempoMap(segments = intervals, playedFraction = { 0.4f }, modifier = Modifier.fillMaxWidth().height(36.dp))
    }
}
