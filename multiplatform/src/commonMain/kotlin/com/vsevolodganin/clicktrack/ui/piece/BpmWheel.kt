package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.detectRadialDragGesture
import com.vsevolodganin.clicktrack.utils.compose.toRadians
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BpmWheel(state: MutableState<BeatsPerMinute>, modifier: Modifier = Modifier, sensitivity: Float = 0.08f) {
    BpmWheel(
        value = state.value,
        onValueChange = { state.value = state.value + it },
        modifier = modifier,
        sensitivity = sensitivity,
    )
}

@Composable
fun BpmWheel(
    value: BeatsPerMinute,
    onValueChange: (BeatsPerMinuteOffset) -> Unit,
    modifier: Modifier = Modifier,
    sensitivity: Float = 0.08f,
) {
    var floatState by remember { mutableStateOf(value.value.toFloat()) }
    val hapticFeedback = LocalHapticFeedback.current
    val validRange = BeatsPerMinute.VALID_TEMPO_RANGE

    Wheel(
        onAngleChange = {
            val floatChange = it * sensitivity
            val newFloatState = floatState + floatChange
            val intChange = newFloatState.roundToInt() - floatState.roundToInt()
            floatState = newFloatState
            if (intChange != 0) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onValueChange(BeatsPerMinuteOffset(intChange))
            }
        },
        modifier = modifier
            .aspectRatio(1f)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.value.toFloat(),
                    range = validRange.first.toFloat()..validRange.last.toFloat(),
                    steps = validRange.last - validRange.first - 1,
                )
                setProgress { target ->
                    val diff = target.roundToInt().coerceIn(validRange) - value.value
                    if (diff != 0) onValueChange(BeatsPerMinuteOffset(diff))
                    true
                }
            },
    )
}

@Composable
private fun Wheel(onAngleChange: (diff: Float) -> Unit, modifier: Modifier = Modifier) {
    var buttonAngle by remember { mutableStateOf(90f) }

    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val width = minWidth
        val height = minHeight
        val widthPx = with(density) { width.toPx() }
        val heightPx = with(density) { height.toPx() }
        val localOnAngleChange by rememberUpdatedState(onAngleChange)

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(widthPx, heightPx) {
                    val center = Offset(x = widthPx / 2, y = heightPx / 2)
                    detectRadialDragGesture(center) { angleDiff ->
                        buttonAngle -= angleDiff
                        localOnAngleChange(angleDiff)
                    }
                },
            shape = CircleShape,
            color = Color.Transparent,
        ) {
            val wheelWidth = width * WHEEL_WIDTH_MULTIPLIER
            val wheelWidthPx = with(density) { wheelWidth.toPx() }

            val wheelColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val tickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            val controllerButtonColor = MaterialTheme.colorScheme.primary

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(wheelWidth / 2),
            ) {
                if (size.maxDimension <= 0) return@Canvas

                drawArc(
                    brush = SolidColor(wheelColor),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(
                        width = wheelWidthPx,
                    ),
                )

                val tickLength = wheelWidthPx * 0.3f
                val tickWidth = wheelWidthPx * 0.06f
                repeat(TICK_COUNT) { index ->
                    val angle = (buttonAngle + index * 360f / TICK_COUNT).toRadians()
                    val direction = Offset(cos(angle), -sin(angle))
                    drawLine(
                        color = tickColor,
                        start = center + direction * (center.x - tickLength / 2),
                        end = center + direction * (center.x + tickLength / 2),
                        strokeWidth = tickWidth,
                    )
                }

                val buttonSize = Size(wheelWidthPx, wheelWidthPx) * 0.4f
                val buttonOffset = Offset(
                    x = (cos(buttonAngle.toRadians()) + 1) * center.x - buttonSize.width / 2,
                    y = (-sin(buttonAngle.toRadians()) + 1) * center.y - buttonSize.height / 2,
                )

                drawArc(
                    color = controllerButtonColor,
                    topLeft = buttonOffset,
                    size = buttonSize,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                )
            }
        }
    }
}

private const val WHEEL_WIDTH_MULTIPLIER = 0.125f
private const val TICK_COUNT = 36

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BpmWheel(
        state = remember { mutableStateOf(60.bpm) },
        modifier = Modifier.size(200.dp),
    )
}
