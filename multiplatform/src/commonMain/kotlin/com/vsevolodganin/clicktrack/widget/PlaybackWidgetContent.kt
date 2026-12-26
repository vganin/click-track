package com.vsevolodganin.clicktrack.widget

import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.general_metronome_click_track_title
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.now_playing_polyrhythm
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_faster
import clicktrack.multiplatform.generated.resources.player_service_notification_slower
import clicktrack.multiplatform.generated.resources.polyrhythms_screen_title
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.player.PLAYING_NOW_TEMPO_STEP
import com.vsevolodganin.clicktrack.player.PlayingNowItem
import com.vsevolodganin.clicktrack.player.cueName
import com.vsevolodganin.clicktrack.player.nextCueDescription
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

data class PlaybackWidgetContent(
    val id: PlayableId,
    val title: String,
    val text: String,
    val tempo: String,
    val tempoUnit: String,
    val previous: PlaybackWidgetButton,
    val play: PlaybackWidgetButton,
    val next: PlaybackWidgetButton,
    val track: Track? = null,
) {
    data class Track(
        val item: PlayingNowItem.Track,
        val textWithTempo: String,
        val nextCue: String,
        val stop: PlaybackWidgetButton,
    )
}

data class PlaybackWidgetButton(val action: PlaybackWidgetAction, val label: String)

enum class PlaybackWidgetAction { START_METRONOME, PAUSE, RESUME, STOP, SLOWER, FASTER, PREVIOUS_CUE, NEXT_CUE }

fun UserPreferencesRepository.playbackWidgetContent(playingNow: Flow<PlayingNowItem?>): Flow<PlaybackWidgetContent> = combine(
    metronomeBpm.flow,
    metronomeTimeSignature.flow,
    polyrhythm.flow,
    playingNow,
) { bpm, timeSignature, polyrhythm, item ->
    when (item) {
        is PlayingNowItem.Track -> clickTrackWidgetContent(item)
        is PlayingNowItem.Polyrhythm -> polyrhythmWidgetContent(polyrhythm, item)
        is PlayingNowItem.Metronome? -> metronomeWidgetContent(bpm, timeSignature, item)
    }
}.distinctUntilChanged()

suspend fun metronomeWidgetContent(
    bpm: BeatsPerMinute,
    timeSignature: TimeSignature,
    item: PlayingNowItem.Metronome?,
) = PlaybackWidgetContent(
    id = ClickTrackId.Builtin.Metronome,
    title = getString(MultiplatformRes.string.general_metronome_click_track_title),
    text = "${timeSignature.noteCount}/${timeSignature.noteValue}",
    tempo = bpm.value.toString(),
    tempoUnit = getString(MultiplatformRes.string.metronome_bpm_label),
    previous = slowerButton(),
    play = when {
        item == null -> button(PlaybackWidgetAction.START_METRONOME, MultiplatformRes.string.general_play)
        item.isPaused -> button(PlaybackWidgetAction.RESUME, MultiplatformRes.string.general_play)
        else -> button(PlaybackWidgetAction.STOP, MultiplatformRes.string.general_stop)
    },
    next = fasterButton(),
)

suspend fun polyrhythmWidgetContent(polyrhythm: TwoLayerPolyrhythm, item: PlayingNowItem.Polyrhythm) = PlaybackWidgetContent(
    id = TwoLayerPolyrhythmId,
    title = getString(MultiplatformRes.string.polyrhythms_screen_title),
    text = getString(MultiplatformRes.string.now_playing_polyrhythm, polyrhythm.layer1, polyrhythm.layer2),
    tempo = polyrhythm.bpm.value.toString(),
    tempoUnit = getString(MultiplatformRes.string.metronome_bpm_label),
    previous = slowerButton(),
    play = if (item.isPaused) {
        button(PlaybackWidgetAction.RESUME, MultiplatformRes.string.general_play)
    } else {
        button(PlaybackWidgetAction.STOP, MultiplatformRes.string.general_stop)
    },
    next = fasterButton(),
)

suspend fun clickTrackWidgetContent(item: PlayingNowItem.Track): PlaybackWidgetContent {
    val clickTrack = item.clickTrack
    val cue = clickTrack.cues[item.cueIndex]
    val cueName = clickTrack.cueName(item.cueIndex)
    val bpm = (cue.bpm + clickTrack.tempoOffset).value
    return PlaybackWidgetContent(
        id = item.id,
        title = clickTrack.name,
        text = cueName,
        tempo = bpm.toString(),
        tempoUnit = getString(MultiplatformRes.string.metronome_bpm_label),
        previous = button(PlaybackWidgetAction.PREVIOUS_CUE, MultiplatformRes.string.play_click_track_previous_cue),
        play = if (item.isPaused) {
            button(PlaybackWidgetAction.RESUME, MultiplatformRes.string.general_play)
        } else {
            button(PlaybackWidgetAction.PAUSE, MultiplatformRes.string.general_pause)
        },
        next = button(PlaybackWidgetAction.NEXT_CUE, MultiplatformRes.string.play_click_track_next_cue),
        track = PlaybackWidgetContent.Track(
            item = item,
            textWithTempo = "${getString(MultiplatformRes.string.bpm_value, bpm)}, $cueName",
            nextCue = clickTrack.nextCueDescription(item.cueIndex),
            stop = button(PlaybackWidgetAction.STOP, MultiplatformRes.string.general_stop),
        ),
    )
}

private suspend fun slowerButton() = PlaybackWidgetButton(
    action = PlaybackWidgetAction.SLOWER,
    label = getString(MultiplatformRes.string.player_service_notification_slower, PLAYING_NOW_TEMPO_STEP),
)

private suspend fun fasterButton() = PlaybackWidgetButton(
    action = PlaybackWidgetAction.FASTER,
    label = getString(MultiplatformRes.string.player_service_notification_faster, PLAYING_NOW_TEMPO_STEP),
)

private suspend fun button(action: PlaybackWidgetAction, label: StringResource) = PlaybackWidgetButton(action, getString(label))
