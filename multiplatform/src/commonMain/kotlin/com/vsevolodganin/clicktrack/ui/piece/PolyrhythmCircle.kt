package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.AnimatableFloat
import com.vsevolodganin.clicktrack.utils.compose.FULL_ANGLE_DEGREES
import com.vsevolodganin.clicktrack.utils.compose.toRadians
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun PolyrhythmCircle(
    outerDotNumber: Int,
    innerDotNumber: Int,
    phase: () -> Float?,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val outerDots = dots(number = outerDotNumber)
    val innerDots = dots(number = innerDotNumber)

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().semantics { contentDescription = description }) {
            val currentPhase = phase()

            drawRing(radiusFraction = OUTER_RING_RADIUS, color = colors.primary.copy(alpha = 0.3f))
            drawRing(radiusFraction = INNER_RING_RADIUS, color = colors.controlContainer)
            if (currentPhase != null) {
                drawLine(
                    color = colors.onSurfaceVariant,
                    start = pointAt(currentPhase, HAND_START_RADIUS),
                    end = pointAt(currentPhase, HAND_END_RADIUS),
                    strokeWidth = size.width * HAND_WIDTH,
                    cap = StrokeCap.Round,
                )
            }
            drawDots(dots = outerDots, radiusFraction = OUTER_RING_RADIUS, color = colors.primary, phase = currentPhase)
            drawDots(dots = innerDots, radiusFraction = INNER_RING_RADIUS, color = colors.onSurface, phase = currentPhase)
        }
        content()
    }
}

private fun DrawScope.drawRing(radiusFraction: Float, color: Color) {
    drawCircle(color = color, radius = size.width * radiusFraction, style = Stroke(width = size.width * RING_WIDTH))
}

private fun DrawScope.drawDots(dots: List<AnimatableFloat>, radiusFraction: Float, color: Color, phase: Float?) {
    val radius = if (dots.size > MANY_DOTS) SMALL_DOT_RADIUS else DOT_RADIUS
    for (dot in dots) {
        val dotPhase = dot.value / FULL_ANGLE_DEGREES
        val pulse = phase?.let { dotPulse(phase = it, dotPhase = dotPhase) } ?: 0f
        drawCircle(
            color = color,
            radius = size.width * (radius + DOT_PULSE * pulse),
            center = pointAt(dotPhase, radiusFraction),
        )
    }
}

internal fun dotPulse(phase: Float, dotPhase: Float): Float {
    val sinceBeat = (phase - dotPhase).mod(1f)
    return (1f - sinceBeat / PULSE_PHASE_LENGTH).coerceAtLeast(0f)
}

private fun DrawScope.pointAt(phase: Float, radiusFraction: Float): Offset {
    val angle = (phase * FULL_ANGLE_DEGREES).toRadians()
    return center + Offset(x = sin(angle), y = -cos(angle)) * (size.width * radiusFraction)
}

@Composable
private fun dots(number: Int): List<AnimatableFloat> {
    val isInspectionMode = LocalInspectionMode.current
    val activeDots = remember {
        mutableStateListOf<AnimatableFloat>().apply {
            if (isInspectionMode) {
                repeat(number) { index -> add(Animatable(FULL_ANGLE_DEGREES / number * index)) }
            }
        }
    }
    val deletedDots = remember { mutableStateListOf<AnimatableFloat>() }

    LaunchedEffect(number) {
        val angleIncrement = FULL_ANGLE_DEGREES / number
        val createdNumber = maxOf(0, number - activeDots.size)
        val deletedNumber = maxOf(0, activeDots.size - number)

        repeat(deletedNumber) {
            deletedDots += activeDots.removeAt(activeDots.lastIndex)
        }

        repeat(createdNumber) {
            activeDots += Animatable(activeDots.lastOrNull()?.value ?: 0f)
        }

        activeDots.forEachIndexed { index, dot ->
            launch {
                dot.animateTo(angleIncrement * index)
            }
        }

        deletedDots.forEach { dot ->
            launch {
                dot.animateTo(activeDots.lastOrNull()?.targetValue ?: 0f)
                deletedDots -= dot
            }
        }
    }

    return activeDots + deletedDots
}

private const val OUTER_RING_RADIUS = 146 / 320f
private const val INNER_RING_RADIUS = 96 / 320f
private const val RING_WIDTH = 12 / 320f
private const val HAND_START_RADIUS = 62 / 320f
private const val HAND_END_RADIUS = 152 / 320f
private const val HAND_WIDTH = 2 / 320f
private const val DOT_RADIUS = 9 / 320f
private const val SMALL_DOT_RADIUS = 6 / 320f
private const val DOT_PULSE = 5 / 320f
private const val PULSE_PHASE_LENGTH = 0.12f
private const val MANY_DOTS = 16

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    PolyrhythmCircle(
        outerDotNumber = 3,
        innerDotNumber = 4,
        phase = { 0.1f },
        description = "",
        modifier = Modifier.size(320.dp),
    )
}
