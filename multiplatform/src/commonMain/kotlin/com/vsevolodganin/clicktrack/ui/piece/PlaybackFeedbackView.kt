package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.vsevolodganin.clicktrack.feedback.PlaybackFeedback
import com.vsevolodganin.clicktrack.utils.compose.KeepScreenOn
import kotlinx.coroutines.launch

@Composable
fun PlaybackFeedbackView(playbackFeedback: PlaybackFeedback) {
    val keepScreenOn by playbackFeedback.keepScreenOn.collectAsState(initial = false)
    if (keepScreenOn) {
        KeepScreenOn()
    }

    val flashAlpha = remember { Animatable(0f) }
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val flashColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(playbackFeedback) {
        playbackFeedback.beats.collect { event ->
            if (event.settings.vibrate) {
                hapticFeedback.performHapticFeedback(
                    if (event.isStrong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                )
            }
            if (event.settings.flash) {
                scope.launch {
                    flashAlpha.snapTo(if (event.isStrong) STRONG_FLASH_ALPHA else WEAK_FLASH_ALPHA)
                    flashAlpha.animateTo(0f, tween(FLASH_FADE_MILLIS))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val alpha = flashAlpha.value
                if (alpha > 0f) drawRect(flashColor.copy(alpha = alpha))
            },
    )
}

private const val STRONG_FLASH_ALPHA = 0.4f
private const val WEAK_FLASH_ALPHA = 0.2f
private const val FLASH_FADE_MILLIS = 180
