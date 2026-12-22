package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.play_click_track_bar
import com.vsevolodganin.clicktrack.model.BarSelector
import com.vsevolodganin.clicktrack.model.CueBars
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.angleChange
import com.vsevolodganin.clicktrack.utils.compose.angleFromTop
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
fun BarRing(
    bars: () -> CueBars,
    isActive: Boolean,
    heldBar: Int?,
    onHoldBar: (bar: Int?) -> Unit,
    onBarSelect: (bar: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentBars by rememberUpdatedState(bars)
    val currentHeldBar by rememberUpdatedState(heldBar)
    val currentOnHoldBar by rememberUpdatedState(onHoldBar)
    val currentOnBarSelect by rememberUpdatedState(onBarSelect)
    val hapticFeedback = LocalHapticFeedback.current
    val description = stringResource(Res.string.play_click_track_bar)

    val idleColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val playedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val currentColor = MaterialTheme.colorScheme.primary
    val ridgeColor = MaterialTheme.colorScheme.onSurface

    var touchAngle by remember { mutableStateOf(0f) }
    val touchLevel by animateFloatAsState(if (heldBar != null) 1f else 0f)

    Canvas(
        modifier = modifier
            .semantics {
                val (current, count) = currentBars().let { it.current to it.count }
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = current.toFloat(),
                    range = 1f..count.toFloat(),
                    steps = (count - 2).coerceAtLeast(0),
                )
                setProgress { target ->
                    currentOnBarSelect(target.roundToInt().coerceIn(1, count) - 1)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val fromCenter = down.position - size.center.toOffset()
                    if (!isOnRing(fromCenter.getDistance(), size.width.toFloat())) return@awaitEachGesture
                    down.consume()

                    val selector = BarSelector(barCount = currentBars().count, turnFraction = angleFromTop(down.position) / 360.0)
                    var isDragged = false
                    var bar = selector.bar
                    touchAngle = angleFromTop(down.position)
                    currentOnHoldBar(bar)
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.changedToUpIgnoreConsumed()) {
                                change.consume()
                                currentOnBarSelect(bar)
                                break
                            }
                            isDragged = isDragged || (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            touchAngle = angleFromTop(change.position)
                            selector.turnBy(this@pointerInput.angleChange(change))
                            change.consume()
                            if (isDragged && selector.bar != bar) {
                                bar = selector.bar
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnHoldBar(bar)
                            }
                        }
                    } finally {
                        currentOnHoldBar(null)
                    }
                }
            },
    ) {
        val currentBars = bars()
        val segmentCount = min(currentBars.count, MAX_SEGMENTS)
        val progress = (currentBars.position / currentBars.count).coerceIn(0.0, 1.0).toFloat() * segmentCount
        val currentSegment = floor(progress).toInt()

        val strokeWidth = size.minDimension * RING_WIDTH_FRACTION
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
        val held = currentHeldBar
        if (held != null) {
            drawSegment(index = held * segmentCount / currentBars.count, fraction = 1f, color = currentColor)
        } else if (isActive && currentSegment < segmentCount) {
            drawSegment(index = currentSegment, fraction = progress - currentSegment, color = currentColor)
        }
        drawRingRidges(color = ridgeColor, rotation = 2.5f, touchAngle = touchAngle, touchLevel = touchLevel)
    }
}

private fun isOnRing(distanceFromCenter: Float, size: Float): Boolean {
    val ringWidth = size * RING_WIDTH_FRACTION
    return distanceFromCenter in size / 2 - ringWidth * 1.5f..size / 2 + ringWidth / 2
}

private const val MAX_SEGMENTS = 64
private const val MAX_GAP_ANGLE = (0.035 * 180 / PI).toFloat()

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BarRing(
        bars = { CueBars(position = 5.4, count = 33) },
        isActive = true,
        heldBar = null,
        onHoldBar = {},
        onBarSelect = {},
        modifier = Modifier.size(208.dp),
    )
}
