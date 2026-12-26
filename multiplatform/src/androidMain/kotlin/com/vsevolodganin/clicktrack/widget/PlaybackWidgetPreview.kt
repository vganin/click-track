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
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlayingNowItem
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1

@Preview
@Composable
fun PlaybackWidgetMetronomePreview() = PlaybackWidgetSizes(metronomeContent(isPlaying = false))

@Preview
@Composable
fun PlaybackWidgetPlayingMetronomePreview() = PlaybackWidgetSizes(metronomeContent(isPlaying = true))

@Preview
@Composable
fun PlaybackWidgetClickTrackPreview() = PlaybackWidgetSizes(clickTrackContent())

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

private fun metronomeContent(isPlaying: Boolean) = PlaybackWidgetContent(
    id = ClickTrackId.Builtin.Metronome,
    title = "Metronome",
    text = "4/4",
    tempo = "120",
    tempoUnit = "BPM",
    previous = PlaybackWidgetButton(PlaybackWidgetAction.SLOWER, "Slower by 5"),
    play = if (isPlaying) {
        PlaybackWidgetButton(PlaybackWidgetAction.STOP, "Stop")
    } else {
        PlaybackWidgetButton(PlaybackWidgetAction.START_METRONOME, "Play")
    },
    next = PlaybackWidgetButton(PlaybackWidgetAction.FASTER, "Faster by 5"),
)

private fun clickTrackContent() = PlaybackWidgetContent(
    id = PREVIEW_CLICK_TRACK_1.id,
    title = "Sunday Morning Rehearsal",
    text = "Chorus",
    tempo = "150",
    tempoUnit = "BPM",
    previous = PlaybackWidgetButton(PlaybackWidgetAction.PREVIOUS_CUE, "Previous cue"),
    play = PlaybackWidgetButton(PlaybackWidgetAction.PAUSE, "Pause"),
    next = PlaybackWidgetButton(PlaybackWidgetAction.NEXT_CUE, "Next cue"),
    track = PlaybackWidgetContent.Track(
        item = PlayingNowItem.Track(PREVIEW_CLICK_TRACK_1.id, PREVIEW_CLICK_TRACK_1.value, cueIndex = 1, isPaused = false),
        textWithTempo = "150 BPM, Chorus",
        nextCue = "Then Bridge, 200 BPM, 4/4",
        stop = PlaybackWidgetButton(PlaybackWidgetAction.STOP, "Stop"),
    ),
)
