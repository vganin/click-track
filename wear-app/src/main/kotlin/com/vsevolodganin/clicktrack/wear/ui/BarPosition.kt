package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlin.time.Duration

@Composable
internal fun rememberBarPosition(playback: PlaybackState?): State<Double?> {
    val position = remember(playback) { mutableStateOf(playback?.barPosition()) }

    LaunchedEffect(playback) {
        if (playback == null || playback.progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            position.value = playback.barPosition()
        }
    }

    return position
}

private fun PlaybackState.barPosition(): Double? {
    val barDuration = duration?.takeIf(Duration::isPositive) ?: return null
    return (progress.realPosition / barDuration).mod(1.0)
}
