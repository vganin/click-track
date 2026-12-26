package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.wear.WearMetronomeState
import com.vsevolodganin.clicktrack.wear.WearPolyrhythmState

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun MetronomeScreenPreview() = MetronomePreview(previewState())

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingMetronomeScreenPreview() = MetronomePreview(previewState(bpm = 208, playingBeat = 2.15))

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ManyBeatsMetronomeScreenPreview() = MetronomePreview(previewState(bpm = 999, beatCount = 16, playingBeat = 0.05))

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun AmbientScreenPreview() = PreviewBox { AmbientScreen(120.bpm) }

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SettingsScreenPreview() = SettingsPreview(hasAudioOutput = true)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun NoOutputSettingsScreenPreview() = SettingsPreview(hasAudioOutput = false)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PolyrhythmScreenPreview() = PolyrhythmPreview(TwoLayerPolyrhythm(120.bpm, layer1 = 3, layer2 = 2))

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingPolyrhythmScreenPreview() = PolyrhythmPreview(
    polyrhythm = TwoLayerPolyrhythm(999.bpm, layer1 = 32, layer2 = 31),
    barPosition = 0.26,
    editedValue = PolyrhythmValue.LAYER_1,
)

@Composable
private fun PolyrhythmPreview(
    polyrhythm: TwoLayerPolyrhythm,
    barPosition: Double? = null,
    editedValue: PolyrhythmValue = PolyrhythmValue.TEMPO,
) = PreviewBox {
    PolyrhythmScreen(
        state = WearPolyrhythmState(
            polyrhythm = polyrhythm,
            isPlaying = barPosition != null,
            playback = barPosition?.let {
                PlaybackState(
                    id = TwoLayerPolyrhythmId,
                    progress = PlayProgress(polyrhythm.durationInTime * it, isPaused = true),
                    duration = polyrhythm.durationInTime,
                )
            },
        ),
        onTempoChange = {},
        onLayer1Change = {},
        onLayer2Change = {},
        onTogglePlay = {},
        initialValue = editedValue,
    )
}

@Composable
private fun MetronomePreview(state: WearMetronomeState) = PreviewBox {
    MetronomeScreen(
        state = state,
        onTempoChange = {},
        onTap = {},
        onTogglePlay = {},
        onSettingsClick = {},
    )
}

@Composable
private fun SettingsPreview(hasAudioOutput: Boolean) = PreviewBox {
    SettingsScreen(
        state = previewState(hasAudioOutput = hasAudioOutput),
        onPolyrhythmClick = {},
        onBeatCountChange = {},
        onSoundChange = {},
        onVibrationChange = {},
    )
}

@Composable
private fun PreviewBox(content: @Composable () -> Unit) = WearTheme {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        content()
    }
}

private fun previewState(
    bpm: Int = 120,
    beatCount: Int = 4,
    playingBeat: Double? = null,
    hasAudioOutput: Boolean = true,
) = WearMetronomeState(
    bpm = bpm.bpm,
    beatCount = beatCount,
    isPlaying = playingBeat != null,
    playback = playingBeat?.let { beat ->
        PlaybackState(
            id = ClickTrackId.Builtin.Metronome,
            progress = PlayProgress(bpm.bpm.interval * beat, isPaused = true),
            duration = bpm.bpm.interval * beatCount,
        )
    },
    isSoundOn = true,
    isVibrationOn = true,
    hasAudioOutput = hasAudioOutput,
)
