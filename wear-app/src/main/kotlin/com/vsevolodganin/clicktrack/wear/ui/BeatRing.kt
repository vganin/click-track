package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlin.math.floor
import kotlin.time.Duration

@Composable
fun BeatRing(playback: PlaybackState?, beatCount: Int, modifier: Modifier = Modifier) {
    var beatPosition by remember(playback, beatCount) { mutableDoubleStateOf(playback.beatPosition(beatCount)) }

    LaunchedEffect(playback, beatCount) {
        if (playback == null || playback.progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            beatPosition = playback.beatPosition(beatCount)
        }
    }

    val idleColor = MaterialTheme.colorScheme.outlineVariant
    val idleStrongColor = MaterialTheme.colorScheme.primary
    val activeColor = MaterialTheme.colorScheme.secondary
    val flashColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier) {
        if (beatCount <= 0) return@Canvas
        val strongStroke = 8.dp.toPx()
        val weakStroke = 5.dp.toPx()
        val inset = strongStroke / 2
        val arcSize = Size(size.width - strongStroke, size.height - strongStroke)
        val capAngle = Math.toDegrees((strongStroke / 2 / (arcSize.width / 2)).toDouble()).toFloat()
        val beatAngle = 360f / beatCount
        val gapAngle = if (beatCount == 1) 0f else GAP_ANGLE + 2 * capAngle
        for (beatIndex in 0 until beatCount) {
            val isStrong = beatIndex == 0
            val isCurrent = beatPosition >= 0 && floor(beatPosition).toInt() == beatIndex
            val color = when {
                isCurrent -> lerp(flashColor, activeColor, ((beatPosition - beatIndex) / FLASH_LENGTH).coerceAtMost(1.0).toFloat())
                isStrong -> idleStrongColor
                else -> idleColor
            }
            drawArc(
                color = color,
                startAngle = -90f + beatAngle * beatIndex + gapAngle / 2,
                sweepAngle = (beatAngle - gapAngle).coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = if (isStrong || isCurrent) strongStroke else weakStroke, cap = StrokeCap.Round),
            )
        }
    }
}

private fun PlaybackState?.beatPosition(beatCount: Int): Double {
    val barDuration = this?.duration?.takeIf(Duration::isPositive) ?: return -1.0
    return (progress.realPosition / barDuration).mod(1.0) * beatCount
}

private const val GAP_ANGLE = 3f
private const val FLASH_LENGTH = 0.35
