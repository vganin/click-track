package com.vsevolodganin.clicktrack.ui.piece.soundlibrary

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.interval
import kotlin.math.floor

const val MAX_BEAT_DOTS = 12

@Composable
fun BeatDots(beatCount: Int, activeBeat: Int?, modifier: Modifier = Modifier) {
    val dotCount = beatCount.coerceIn(1, MAX_BEAT_DOTS)
    Row(
        modifier = modifier
            .height(10.dp)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(dotCount) { index ->
            val isActive = activeBeat == index
            val isStrong = index == 0
            val color by animateColorAsState(
                when {
                    isActive && isStrong -> MaterialTheme.colorScheme.primary
                    isActive -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
            )
            val scale by animateFloatAsState(if (isActive) 1.3f else 1f)
            Box(
                modifier = Modifier
                    .size(if (isStrong) 10.dp else 7.dp)
                    .scale(scale)
                    .background(color, CircleShape),
            )
        }
    }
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
