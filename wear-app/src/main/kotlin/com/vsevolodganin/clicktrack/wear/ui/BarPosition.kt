package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlin.time.Duration

@Composable
internal fun rememberBarPosition(playback: PlaybackState?): State<Double?> = rememberWhilePlaying(playback) { playback?.barPosition() }

@Composable
internal fun <T> rememberWhilePlaying(playback: PlaybackState?, key: Any? = null, value: () -> T): State<T> {
    val position = remember(playback, key) { mutableStateOf(value()) }

    val currentValue by rememberUpdatedState(value)

    LaunchedEffect(playback, key) {
        if (playback == null || playback.progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            position.value = currentValue()
        }
    }

    return position
}

private fun PlaybackState.barPosition(): Double? {
    val barDuration = duration?.takeIf(Duration::isPositive) ?: return null
    return (progress.realPosition / barDuration).mod(1.0)
}
