package com.vsevolodganin.clicktrack.widget

import clicktrack.multiplatform.generated.resources.general_metronome_click_track_title
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.player_service_notification_faster
import clicktrack.multiplatform.generated.resources.player_service_notification_slower
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.player.PLAYING_NOW_TEMPO_STEP
import com.vsevolodganin.clicktrack.player.PlayingNow
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

data class PlaybackWidgetContent(
    val title: String,
    val text: String,
    val tempo: String,
    val tempoUnit: String,
    val slower: PlaybackWidgetButton,
    val play: PlaybackWidgetButton,
    val faster: PlaybackWidgetButton,
)

data class PlaybackWidgetButton(val action: PlaybackWidgetAction, val label: String)

enum class PlaybackWidgetAction { START_METRONOME, RESUME, STOP, SLOWER, FASTER }

suspend fun metronomeWidgetContent(
    bpm: BeatsPerMinute,
    timeSignature: TimeSignature,
    playingNow: PlayingNow.Item?,
): PlaybackWidgetContent {
    val metronome = playingNow?.takeIf { it.id == ClickTrackId.Builtin.Metronome }
    return PlaybackWidgetContent(
        title = getString(MultiplatformRes.string.general_metronome_click_track_title),
        text = "${timeSignature.noteCount}/${timeSignature.noteValue}",
        tempo = bpm.value.toString(),
        tempoUnit = getString(MultiplatformRes.string.metronome_bpm_label),
        slower = PlaybackWidgetButton(
            action = PlaybackWidgetAction.SLOWER,
            label = getString(MultiplatformRes.string.player_service_notification_slower, PLAYING_NOW_TEMPO_STEP),
        ),
        play = when {
            metronome == null -> PlaybackWidgetButton(
                action = PlaybackWidgetAction.START_METRONOME,
                label = getString(MultiplatformRes.string.general_play),
            )
            metronome.isPaused -> PlaybackWidgetButton(
                action = PlaybackWidgetAction.RESUME,
                label = getString(MultiplatformRes.string.general_play),
            )
            else -> PlaybackWidgetButton(
                action = PlaybackWidgetAction.STOP,
                label = getString(MultiplatformRes.string.general_stop),
            )
        },
        faster = PlaybackWidgetButton(
            action = PlaybackWidgetAction.FASTER,
            label = getString(MultiplatformRes.string.player_service_notification_faster, PLAYING_NOW_TEMPO_STEP),
        ),
    )
}
