package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.tooling.preview.devices.WearDevices
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.training.TrainingClickTrackGenerator
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import com.vsevolodganin.clicktrack.training.toValidState
import com.vsevolodganin.clicktrack.wear.ClickTrackStart
import com.vsevolodganin.clicktrack.wear.CueValue
import com.vsevolodganin.clicktrack.wear.TrainingValue
import com.vsevolodganin.clicktrack.wear.WearClickTrackState
import com.vsevolodganin.clicktrack.wear.WearMetronomeState
import com.vsevolodganin.clicktrack.wear.WearPolyrhythmState
import com.vsevolodganin.clicktrack.wear.WearTrainingState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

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
fun NoOutputSettingsScreenPreview() = SettingsPreview(hasAudioOutput = false, firstItem = 7)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledSettingsScreenPreview() = SettingsPreview(hasAudioOutput = true, firstItem = 5)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SubdivisionScreenPreview() = SubdivisionPreview(NotePattern.STRAIGHT_X2)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledSubdivisionScreenPreview() = SubdivisionPreview(NotePattern.SEPTUPLET_X2)

@Composable
private fun SubdivisionPreview(pattern: NotePattern) = PreviewBox {
    SubdivisionScreen(pattern = pattern, timeSignature = TimeSignature(4, 4), onSelect = {})
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingScreenPreview() = TrainingPreview(firstItem = 0)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledTrainingScreenPreview() = TrainingPreview(firstItem = 4)

@Composable
private fun TrainingPreview(firstItem: Int) = PreviewBox {
    TrainingScreen(
        state = WearTrainingState(
            settings = previewTrainingSettings,
            clickTrack = TrainingClickTrackGenerator().generate(previewTrainingSettings.toValidState(), name = ""),
        ),
        onValueClick = {},
        onCreate = {},
        listState = rememberTransformingLazyColumnState(initialAnchorItemIndex = firstItem),
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingEndingScreenPreview() = TrainingValuePreview(previewTrainingSettings, TrainingValue.ENDING)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingTempoChangeScreenPreview() = TrainingValuePreview(
    settings = previewTrainingSettings.withEndingKind(TrainingEndingKind.BY_TIME).withMode(TrainingMode.DECREASE_TEMPO),
    value = TrainingValue.TEMPO_CHANGE,
)

@Composable
private fun TrainingValuePreview(settings: TrainingSettings, value: TrainingValue) = PreviewBox {
    TrainingValueScreen(settings = settings, value = value, onChange = {}, onModeClick = {})
}

private val previewTrainingSettings = TrainingSettings(
    startingTempo = 120.bpm,
    mode = TrainingMode.INCREASE_TEMPO,
    tempoChange = 5.bpm,
    segmentLength = CueDuration.Measures(4),
    endingKind = TrainingEndingKind.BY_TEMPO,
)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SoundsScreenPreview() = PreviewBox {
    SoundsScreen(
        selectedId = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES),
        isPlaying = false,
        canListen = true,
        onSelect = {},
        onListenToggle = {},
    )
}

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

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ClickTracksScreenPreview() = PreviewBox {
    ClickTracksScreen(
        clickTracks = listOf(
            previewClickTrack,
            previewClickTrack.copy(name = "A song with a name that takes more than one line", cues = previewClickTrack.cues.take(1)),
        ).mapIndexed { index, clickTrack -> ClickTrackWithDatabaseId(ClickTrackId.Database(index.toLong()), clickTrack) },
        onClick = {},
        onNewClick = {},
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EmptyClickTracksScreenPreview() = PreviewBox { ClickTracksScreen(clickTracks = emptyList(), onClick = {}, onNewClick = {}) }

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ClickTrackScreenPreview() = ClickTrackPreview(previewClickTrack)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingClickTrackScreenPreview() = ClickTrackPreview(
    clickTrack = previewClickTrack.copy(name = "A song with a long name", tempoOffset = BeatsPerMinuteOffset(2)),
    position = previewClickTrack.startOfCue(2) + 187.bpm.interval * 8.15,
)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PausedClickTrackScreenPreview() = ClickTrackPreview(
    clickTrack = previewClickTrack,
    start = ClickTrackStart(ClickTrackId.Database(0), cueIndex = 1, cueProgress = 0.355, seekCount = 1),
)

@Composable
private fun ClickTrackPreview(clickTrack: ClickTrack, position: Duration? = null, start: ClickTrackStart? = null) = PreviewBox {
    ClickTrackScreen(
        state = WearClickTrackState(
            clickTrack = clickTrack,
            isPlaying = position != null,
            playback = position?.let {
                PlaybackState(
                    id = ClickTrackId.Database(0),
                    progress = PlayProgress(it, isPaused = true),
                    duration = clickTrack.durationInTime,
                )
            },
            start = start,
        ),
        onCueSelect = {},
        onTogglePlay = {},
        onEditClick = {},
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditClickTrackScreenPreview() = PreviewBox {
    EditClickTrackScreen(
        clickTrack = previewClickTrack,
        onNameClick = {},
        onLoopChange = {},
        onCueClick = {},
        onCueAdd = {},
        onDelete = {},
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditCueScreenPreview() = EditCuePreview(firstItem = 0)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledEditCueScreenPreview() = EditCuePreview(firstItem = 3)

@Composable
private fun EditCuePreview(firstItem: Int) = PreviewBox {
    EditCueScreen(
        clickTrack = previewClickTrack,
        index = 1,
        onNameClick = {},
        onValueClick = {},
        onSubdivisionClick = {},
        onMove = {},
        onDuplicate = {},
        onDelete = {},
        listState = rememberTransformingLazyColumnState(initialAnchorItemIndex = firstItem),
    )
}

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTempoScreenPreview() = EditValuePreview(CueValue.TEMPO)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTimeSignatureScreenPreview() = EditValuePreview(CueValue.TIME_SIGNATURE)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditLengthScreenPreview() = EditValuePreview(CueValue.LENGTH)

@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTimeScreenPreview() = EditValuePreview(CueValue.LENGTH, CueDuration.Time(10.hours))

@Composable
private fun EditValuePreview(value: CueValue, duration: CueDuration = CueDuration.Measures(128)) = PreviewBox {
    EditValueScreen(
        cue = previewClickTrack.cues[2].copy(duration = duration),
        value = value,
        onChange = {},
        onModeClick = {},
    )
}

private val previewClickTrack = ClickTrack(
    name = "Song",
    cues = listOf(
        Cue(bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(8)),
        Cue(name = "Verse", bpm = 96.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(16)),
        Cue(name = "Bridge with a long name", bpm = 187.bpm, timeSignature = TimeSignature(7, 8), duration = CueDuration.Measures(128)),
    ),
    loop = false,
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
private fun SettingsPreview(hasAudioOutput: Boolean, firstItem: Int = 0) = PreviewBox {
    SettingsScreen(
        state = previewState(hasAudioOutput = hasAudioOutput),
        onClickTracksClick = {},
        onPolyrhythmClick = {},
        onTrainingClick = {},
        onBeatCountChange = {},
        onSubdivisionClick = {},
        onSoundsClick = {},
        onSoundChange = {},
        onVibrationChange = {},
        listState = rememberTransformingLazyColumnState(initialAnchorItemIndex = firstItem),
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
    timeSignature = TimeSignature(beatCount, 4),
    pattern = NotePattern.TRIPLET_X2,
    isPlaying = playingBeat != null,
    playback = playingBeat?.let { beat ->
        PlaybackState(
            id = ClickTrackId.Builtin.Metronome,
            progress = PlayProgress(bpm.bpm.interval * beat, isPaused = true),
            duration = bpm.bpm.interval * beatCount,
        )
    },
    soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES),
    isSoundOn = true,
    isVibrationOn = true,
    hasAudioOutput = hasAudioOutput,
)
