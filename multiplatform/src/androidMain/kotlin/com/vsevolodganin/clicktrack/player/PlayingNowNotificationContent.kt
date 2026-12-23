package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.cue_default_name
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.now_playing_metronome
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_faster
import clicktrack.multiplatform.generated.resources.player_service_notification_next_cue
import clicktrack.multiplatform.generated.resources.player_service_notification_next_end
import clicktrack.multiplatform.generated.resources.player_service_notification_paused
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import clicktrack.multiplatform.generated.resources.player_service_notification_resume
import clicktrack.multiplatform.generated.resources.player_service_notification_slower
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

data class PlayingNowNotificationContent(
    val title: String,
    val text: String,
    val status: String?,
    val next: String?,
    val track: Track?,
    val actions: List<Action>,
) {
    data class Track(val clickTrack: ClickTrack, val cueIndex: Int)

    data class Action(val type: PlayingNowAction, val label: String)

    val isPaused: Boolean get() = actions.any { it.type == PlayingNowAction.RESUME }
}

enum class PlayingNowAction { PREVIOUS_CUE, NEXT_CUE, SLOWER, FASTER, PAUSE, RESUME, STOP }

const val PLAYING_NOW_TEMPO_STEP = 5

suspend fun clickTrackNotificationContent(clickTrack: ClickTrack, cueIndex: Int, isPaused: Boolean): PlayingNowNotificationContent {
    val nextCueIndex = clickTrack.nextCueIndex(cueIndex)
    return PlayingNowNotificationContent(
        title = clickTrack.name,
        text = clickTrack.cueDescription(cueIndex),
        status = status(isPaused),
        next = if (nextCueIndex != null) {
            getString(MultiplatformRes.string.player_service_notification_next_cue, clickTrack.cueDescription(nextCueIndex))
        } else {
            getString(MultiplatformRes.string.player_service_notification_next_end)
        },
        track = PlayingNowNotificationContent.Track(clickTrack, cueIndex),
        actions = listOf(
            PlayingNowNotificationContent.Action(
                type = PlayingNowAction.PREVIOUS_CUE,
                label = getString(MultiplatformRes.string.play_click_track_previous_cue),
            ),
            pauseOrResume(isPaused),
            PlayingNowNotificationContent.Action(
                type = PlayingNowAction.NEXT_CUE,
                label = getString(MultiplatformRes.string.play_click_track_next_cue),
            ),
            stop(),
        ),
    )
}

suspend fun metronomeNotificationContent(metronome: ClickTrack, isPaused: Boolean): PlayingNowNotificationContent {
    val cue = metronome.cues.single()
    return PlayingNowNotificationContent(
        title = metronome.name,
        text = getString(
            MultiplatformRes.string.now_playing_metronome,
            cue.bpm.value,
            cue.timeSignature.noteCount,
            cue.timeSignature.noteValue,
        ),
        status = status(isPaused),
        next = null,
        track = null,
        actions = tempoActions(isPaused),
    )
}

suspend fun polyrhythmNotificationContent(polyrhythm: TwoLayerPolyrhythm, isPaused: Boolean) = PlayingNowNotificationContent(
    title = getString(
        MultiplatformRes.string.player_service_notification_polyrhythm_title,
        polyrhythm.layer1,
        polyrhythm.layer2,
    ),
    text = getString(MultiplatformRes.string.bpm_value, polyrhythm.bpm.value),
    status = status(isPaused),
    next = null,
    track = null,
    actions = tempoActions(isPaused),
)

private suspend fun ClickTrack.cueDescription(index: Int): String {
    val cue = cues.getOrNull(index) ?: return ""
    return getString(
        MultiplatformRes.string.player_service_notification_cue,
        cue.name?.takeIf(String::isNotBlank) ?: getString(MultiplatformRes.string.cue_default_name, index + 1),
        (cue.bpm + tempoOffset).value,
        cue.timeSignature.noteCount,
        cue.timeSignature.noteValue,
    )
}

private suspend fun status(isPaused: Boolean): String? {
    return if (isPaused) getString(MultiplatformRes.string.player_service_notification_paused) else null
}

private suspend fun tempoActions(isPaused: Boolean) = listOf(
    PlayingNowNotificationContent.Action(
        type = PlayingNowAction.SLOWER,
        label = getString(MultiplatformRes.string.player_service_notification_slower, PLAYING_NOW_TEMPO_STEP),
    ),
    pauseOrResume(isPaused),
    PlayingNowNotificationContent.Action(
        type = PlayingNowAction.FASTER,
        label = getString(MultiplatformRes.string.player_service_notification_faster, PLAYING_NOW_TEMPO_STEP),
    ),
    stop(),
)

private suspend fun pauseOrResume(isPaused: Boolean) = PlayingNowNotificationContent.Action(
    type = if (isPaused) PlayingNowAction.RESUME else PlayingNowAction.PAUSE,
    label = getString(
        if (isPaused) MultiplatformRes.string.player_service_notification_resume else MultiplatformRes.string.general_pause,
    ),
)

private suspend fun stop() = PlayingNowNotificationContent.Action(
    type = PlayingNowAction.STOP,
    label = getString(MultiplatformRes.string.general_stop),
)
