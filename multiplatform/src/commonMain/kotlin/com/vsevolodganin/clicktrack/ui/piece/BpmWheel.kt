package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.vsevolodganin.clicktrack.utils.compose.angleFromTop
import com.vsevolodganin.clicktrack.utils.compose.detectRadialDragGesture
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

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
    isTurnHintNeeded: Boolean = false,
    onTurnHintShow: () -> Unit = {},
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
        isTurnHintNeeded = isTurnHintNeeded,
        onTurnHintShow = onTurnHintShow,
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
private fun Wheel(
    onAngleChange: (diff: Float) -> Unit,
    isTurnHintNeeded: Boolean,
    onTurnHintShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var wheelAngle by remember { mutableStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }
    var touchAngle by remember { mutableStateOf(0f) }
    val touchLevel by animateFloatAsState(if (isHeld) 1f else 0f)
    val turnHintAngle = remember { Animatable(0f) }
    val localOnAngleChange by rememberUpdatedState(onAngleChange)

    TurnHint(
        angle = turnHintAngle,
        isNeeded = isTurnHintNeeded,
        isHeld = isHeld,
        onShow = onTurnHintShow,
    )

    val wheelColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val ridgeColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touchAngle = angleFromTop(down.position)
                    isHeld = true
                    try {
                        do {
                            val event = awaitPointerEvent()
                            event.changes.firstOrNull { it.pressed }?.let { touchAngle = angleFromTop(it.position) }
                        } while (event.changes.any { it.pressed })
                    } finally {
                        isHeld = false
                    }
                }
            }
            .pointerInput(Unit) {
                detectRadialDragGesture { angleDiff ->
                    wheelAngle += angleDiff
                    localOnAngleChange(angleDiff)
                }
            },
    ) {
        val wheelWidth = size.minDimension * RING_WIDTH_FRACTION
        drawCircle(color = wheelColor, radius = (size.minDimension - wheelWidth) / 2, style = Stroke(width = wheelWidth))
        drawRingRidges(
            color = ridgeColor,
            rotation = wheelAngle + turnHintAngle.value,
            touchAngle = touchAngle,
            touchLevel = touchLevel,
        )
    }
}

@Composable
private fun TurnHint(angle: Animatable<Float, AnimationVector1D>, isNeeded: Boolean, isHeld: Boolean, onShow: () -> Unit) {
    val isNeededInitially = remember { isNeeded }
    var isFinished by remember { mutableStateOf(!isNeededInitially) }

    LaunchedEffect(isHeld) {
        if (isFinished) return@LaunchedEffect
        if (isHeld) {
            isFinished = true
            angle.snapTo(0f)
            return@LaunchedEffect
        }
        delay(TURN_HINT_DELAY)
        onShow()
        angle.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = TURN_HINT_DURATION_MILLIS
                TURN_HINT_ANGLE at TURN_HINT_DURATION_MILLIS / 4
                -TURN_HINT_ANGLE * 0.8f at TURN_HINT_DURATION_MILLIS * 3 / 4
            },
        )
        isFinished = true
    }
}

private const val TURN_HINT_ANGLE = 11f
private const val TURN_HINT_DURATION_MILLIS = 1100
private val TURN_HINT_DELAY = 500.milliseconds

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BpmWheel(
        state = remember { mutableStateOf(60.bpm) },
        modifier = Modifier.size(200.dp),
    )
}
