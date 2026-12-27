package com.vsevolodganin.clicktrack.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@Preview
@Composable
fun PlaybackWidgetMetronomePreview() = PlaybackWidgetSizes(previewContent(isPlaying = false))

@Preview
@Composable
fun PlaybackWidgetPlayingMetronomePreview() = PlaybackWidgetSizes(previewContent(isPlaying = true))

@Composable
private fun PlaybackWidgetSizes(content: PlaybackWidgetContent) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF7A8794))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        listOf(
            DpSize(110.dp, 56.dp),
            DpSize(170.dp, 90.dp),
            DpSize(245.dp, 56.dp),
            DpSize(360.dp, 90.dp),
            DpSize(245.dp, 120.dp),
            DpSize(360.dp, 200.dp),
        )
            .forEach { size ->
                AndroidView(
                    factory = { context ->
                        val widgetSize = PlaybackWidgetSize.fitting(size.width.value.toInt(), size.height.value.toInt())
                        playbackWidgetView(context, content, widgetSize, intents = null).apply(context, null)
                    },
                    modifier = Modifier.size(size),
                )
            }
    }
}

private fun previewContent(isPlaying: Boolean) = PlaybackWidgetContent(
    title = "Metronome",
    text = "4/4",
    tempo = "120",
    tempoUnit = "BPM",
    slower = PlaybackWidgetButton(PlaybackWidgetAction.SLOWER, "Slower by 5"),
    play = if (isPlaying) {
        PlaybackWidgetButton(PlaybackWidgetAction.STOP, "Stop")
    } else {
        PlaybackWidgetButton(PlaybackWidgetAction.START_METRONOME, "Play")
    },
    faster = PlaybackWidgetButton(PlaybackWidgetAction.FASTER, "Faster by 5"),
)
