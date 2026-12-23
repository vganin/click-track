package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_faster
import clicktrack.multiplatform.generated.resources.player_service_notification_resume
import clicktrack.multiplatform.generated.resources.player_service_notification_slower
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

data class PlayingNowButton(val action: PlayingNowAction, val label: String)

enum class PlayingNowAction { PREVIOUS_CUE, NEXT_CUE, SLOWER, FASTER, PAUSE, RESUME, STOP }

const val PLAYING_NOW_TEMPO_STEP = 5

suspend fun cueButtons(isPaused: Boolean): List<PlayingNowButton> = listOf(
    PlayingNowButton(PlayingNowAction.PREVIOUS_CUE, getString(MultiplatformRes.string.play_click_track_previous_cue)),
    pauseOrResumeButton(isPaused),
    PlayingNowButton(PlayingNowAction.NEXT_CUE, getString(MultiplatformRes.string.play_click_track_next_cue)),
    stopButton(),
)

suspend fun tempoButtons(isPaused: Boolean): List<PlayingNowButton> = listOf(
    PlayingNowButton(
        action = PlayingNowAction.SLOWER,
        label = getString(MultiplatformRes.string.player_service_notification_slower, PLAYING_NOW_TEMPO_STEP),
    ),
    pauseOrResumeButton(isPaused),
    PlayingNowButton(
        action = PlayingNowAction.FASTER,
        label = getString(MultiplatformRes.string.player_service_notification_faster, PLAYING_NOW_TEMPO_STEP),
    ),
    stopButton(),
)

fun UserPreferencesRepository.changeTempo(id: PlayableId?, difference: Int) {
    when (id) {
        ClickTrackId.Builtin.Metronome -> metronomeBpm.edit { it + BeatsPerMinuteOffset(difference) }
        TwoLayerPolyrhythmId -> polyrhythm.edit { it.copy(bpm = it.bpm + BeatsPerMinuteOffset(difference)) }
        else -> Unit
    }
}

private suspend fun pauseOrResumeButton(isPaused: Boolean) = if (isPaused) {
    PlayingNowButton(PlayingNowAction.RESUME, getString(MultiplatformRes.string.player_service_notification_resume))
} else {
    PlayingNowButton(PlayingNowAction.PAUSE, getString(MultiplatformRes.string.general_pause))
}

private suspend fun stopButton() = PlayingNowButton(PlayingNowAction.STOP, getString(MultiplatformRes.string.general_stop))
