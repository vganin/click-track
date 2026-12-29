package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.tempoRange
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@Composable
fun CueStrip(
    clickTrack: ClickTrack,
    modifier: Modifier = Modifier,
    progress: PlayProgress? = null,
    selectedCueIndex: Int? = null,
    isPlayheadVisible: Boolean = false,
    filledFraction: Float? = null,
    section: CueSection? = null,
) {
    val segments = remember(clickTrack) { clickTrack.cueStripSegments() }
    val position = remember(clickTrack, progress) { mutableStateOf(progress?.realPosition) }

    LaunchedEffect(clickTrack, progress) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            position.value = progress.realPosition
        }
    }

    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val idleFillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val activeFillColor = MaterialTheme.colorScheme.primary
    val playheadColor = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier) {
        val gap = min(SEGMENT_GAP.toPx(), size.width / segments.size.coerceAtLeast(1) / 4)
        val current = position.value?.let(clickTrack::cueAt)

        segments.forEachIndexed { index, segment ->
            val left = segment.start * size.width
            val width = (segment.end - segment.start) * size.width - if (index == segments.lastIndex) 0f else gap
            if (width <= 0f) return@forEachIndexed

            val radius = CornerRadius(min(SEGMENT_CORNER_RADIUS.toPx(), width / 3))
            val shape = Path().apply { addRoundRect(RoundRect(left, 0f, left + width, size.height, radius)) }

            clipPath(shape) {
                val alpha = if (section == null || index in section.indices || index == selectedCueIndex) 1f else OUTSIDE_SECTION_ALPHA
                val fillColor = if (index == selectedCueIndex) activeFillColor else idleFillColor
                drawRect(color = trackColor, topLeft = Offset(left, 0f), size = Size(width, size.height), alpha = alpha)
                drawFill(segment, left, width, width, fillColor, alpha)
                if (filledFraction != null) {
                    drawFill(segment, left, width, (filledFraction * size.width - left).coerceIn(0f, width), activeFillColor)
                }
                if (current?.index == index && current.duration > Duration.ZERO) {
                    val playedFraction = (current.elapsed / current.duration).toFloat()
                    drawFill(segment, left, width, width * playedFraction, activeFillColor)
                }
            }
        }

        if (isPlayheadVisible && current != null && clickTrack.durationInTime > Duration.ZERO) {
            val fraction = ((current.start + current.elapsed) / clickTrack.durationInTime).toFloat()
            val playheadWidth = PLAYHEAD_WIDTH.toPx()
            val overhang = PLAYHEAD_OVERHANG.toPx()
            drawRoundRect(
                color = playheadColor,
                topLeft = Offset(fraction * size.width - playheadWidth / 2, -overhang),
                size = Size(playheadWidth, size.height + overhang * 2),
                cornerRadius = CornerRadius(playheadWidth / 2),
            )
        }
    }
}

private fun DrawScope.drawFill(
    segment: CueStripSegment,
    left: Float,
    width: Float,
    filledWidth: Float,
    color: Color,
    alpha: Float = 1f,
) {
    val fill = tempoFillPath(
        left = left,
        right = left + width,
        startTop = size.height * (1f - segment.fillLevel),
        endTop = size.height * (1f - segment.endFillLevel),
        bottom = size.height,
    )
    clipRect(right = left + filledWidth) { drawPath(path = fill, color = color, alpha = alpha) }
}

internal fun tempoFillPath(left: Float, right: Float, startTop: Float, endTop: Float, bottom: Float) = Path().apply {
    moveTo(left, startTop)
    lineTo(right, endTop)
    lineTo(right, bottom)
    lineTo(left, bottom)
    close()
}

data class CueStripSegment(val start: Float, val end: Float, val fillLevel: Float, val endFillLevel: Float = fillLevel) {
    val averageFillLevel: Float get() = (fillLevel + endFillLevel) / 2
}

internal fun ClickTrack.cueStripSegments(): List<CueStripSegment> {
    val total = durationInTime
    if (total <= Duration.ZERO) return emptyList()

    val tempoRange = tempoRange()

    var elapsed = Duration.ZERO
    return cues.map { cue ->
        val start = elapsed
        val tempoCurve = cue.tempoCurve(tempoOffset)
        elapsed += tempoCurve.duration
        CueStripSegment(
            start = (start / total).toFloat(),
            end = (elapsed / total).toFloat(),
            fillLevel = tempoFillLevel(tempoCurve.start.value, tempoRange),
            endFillLevel = tempoFillLevel(tempoCurve.end.value, tempoRange),
        )
    }
}

internal fun tempoFillLevel(tempo: Int, tempoRange: IntRange): Float {
    val middle = (tempoRange.first + tempoRange.last) / 2f
    val span = (tempoRange.last - tempoRange.first).coerceAtLeast(MIN_TEMPO_SPAN)
    return MIDDLE_FILL_LEVEL + FILL_LEVEL_SPAN * (tempo - middle) / span
}

private const val MIN_TEMPO_SPAN = 30
private const val OUTSIDE_SECTION_ALPHA = 0.3f
private const val MIDDLE_FILL_LEVEL = 0.7f
private const val FILL_LEVEL_SPAN = 0.6f
private val SEGMENT_GAP = 2.dp
private val SEGMENT_CORNER_RADIUS = 4.dp
private val PLAYHEAD_WIDTH = 2.dp
private val PLAYHEAD_OVERHANG = 4.dp

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    CueStrip(
        clickTrack = PREVIEW_CLICK_TRACK_1.value,
        progress = PlayProgress(2.seconds, isPaused = true),
        isPlayheadVisible = true,
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(56.dp),
    )
}
