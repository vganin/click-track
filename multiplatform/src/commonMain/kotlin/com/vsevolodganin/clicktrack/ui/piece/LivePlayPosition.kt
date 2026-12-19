package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.vsevolodganin.clicktrack.model.PlayProgress
import kotlin.time.Duration

@Composable
fun rememberLivePlayPosition(progress: PlayProgress?): State<Duration?> {
    val position = remember(progress) { mutableStateOf(progress?.realPosition) }
    LaunchedEffect(progress) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            position.value = progress.realPosition
        }
    }
    return position
}
