package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.math.floor

const val MAX_BEAT_DOTS = 12

@Composable
fun BeatDots(
    accents: List<BeatAccent>,
    activeBeat: Int?,
    modifier: Modifier = Modifier,
    dotSize: Dp = 10.dp,
) {
    Row(
        modifier = modifier
            .height(dotSize)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(dotSize / 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        accents.take(MAX_BEAT_DOTS).forEachIndexed { index, accent ->
            BeatDot(accent = accent, isActive = activeBeat == index, size = dotSize)
        }
    }
}

@Composable
private fun BeatDot(accent: BeatAccent, isActive: Boolean, size: Dp) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        when (accent) {
            BeatAccent.STRONG -> colors.primary
            BeatAccent.WEAK -> if (isActive) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.5f)
            BeatAccent.MUTED -> if (isActive) colors.onSurface else colors.outline
        },
    )
    val scale by animateFloatAsState(if (isActive) 1.3f else 1f)
    val shapeModifier = Modifier
        .size(if (accent == BeatAccent.STRONG) size else size * 0.7f)
        .scale(scale)
    Box(
        modifier = when (accent) {
            BeatAccent.MUTED -> shapeModifier.border(size * 0.15f, color, CircleShape)
            else -> shapeModifier.background(color, CircleShape)
        },
    )
}

@Composable
fun rememberActiveBeat(progress: PlayProgress?, bpm: BeatsPerMinute, beatCount: Int): State<Int?> {
    val activeBeat = remember(progress, bpm, beatCount) { mutableStateOf(progress?.activeBeat(bpm, beatCount)) }
    LaunchedEffect(progress, bpm, beatCount) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            activeBeat.value = progress.activeBeat(bpm, beatCount)
        }
    }
    return activeBeat
}

fun PlayProgress.activeBeat(bpm: BeatsPerMinute, beatCount: Int): Int? {
    if (beatCount <= 0) return null
    val beats = realPosition / bpm.interval
    if (beats < 0) return null
    return floor(beats).toInt().mod(beatCount)
}

@Preview
@Composable
private fun BeatDotsPreview() = ClickTrackTheme {
    BeatDots(
        accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.WEAK),
        activeBeat = 1,
    )
}
