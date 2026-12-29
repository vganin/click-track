package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.vsevolodganin.clicktrack.feedback.BeatFlash
import com.vsevolodganin.clicktrack.ui.screen.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun BeatFlashOverlay(flashes: Flow<BeatFlash>, modifier: Modifier = Modifier) {
    var alpha by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(flashes) {
        flashes.collectLatest { flash ->
            val peakAlpha = if (flash.isStrong) STRONG_FLASH_ALPHA else WEAK_FLASH_ALPHA
            val start = withFrameNanos { it }
            alpha = peakAlpha
            while (alpha > 0f) {
                val elapsed = withFrameNanos { it } - start
                alpha = peakAlpha * (1f - elapsed.toFloat() / FLASH_NANOS).coerceAtLeast(0f)
            }
        }
    }

    BeatFlashOverlay(alpha = { alpha }, modifier = modifier)
}

@Composable
private fun BeatFlashOverlay(alpha: () -> Float, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onBackground
    Canvas(modifier) {
        if (alpha() > 0f) drawRect(color = color, alpha = alpha())
    }
}

private const val STRONG_FLASH_ALPHA = 0.5f
private const val WEAK_FLASH_ALPHA = 0.2f
private val FLASH_NANOS = 200.milliseconds.inWholeNanoseconds

@Preview
@Composable
fun BeatFlashPreview() = Box {
    MetronomeScreenPreview()
    ClickTrackTheme {
        BeatFlashOverlay(alpha = { STRONG_FLASH_ALPHA }, modifier = Modifier.fillMaxSize())
    }
}
