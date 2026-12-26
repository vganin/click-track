package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.bpm_value
import clicktrack.multiplatform.generated.resources.now_playing_metronome
import clicktrack.multiplatform.generated.resources.player_service_notification_paused
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import org.jetbrains.compose.resources.getString

data class PlayingNowNotificationContent(
    val title: String,
    val text: String,
    val status: String?,
    val next: String?,
    val track: Track?,
    val buttons: List<PlayingNowButton>,
    val artwork: PlayerArtwork,
) {
    data class Track(val clickTrack: ClickTrack, val cueIndex: Int)

    val isPaused: Boolean get() = buttons.any { it.action == PlayingNowAction.RESUME }
}

suspend fun clickTrackNotificationContent(clickTrack: ClickTrack, cueIndex: Int, isPaused: Boolean): PlayingNowNotificationContent {
    return PlayingNowNotificationContent(
        title = clickTrack.name,
        text = clickTrack.cueDescription(cueIndex),
        status = status(isPaused),
        next = clickTrack.nextCueDescription(cueIndex),
        track = PlayingNowNotificationContent.Track(clickTrack, cueIndex),
        buttons = cueButtons(isPaused),
        artwork = clickTrackPlayerArtwork(clickTrack, cueIndex),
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
        buttons = tempoButtons(isPaused),
        artwork = metronomePlayerArtwork(metronome),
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
    buttons = tempoButtons(isPaused),
    artwork = polyrhythmPlayerArtwork(polyrhythm),
)

private suspend fun status(isPaused: Boolean): String? {
    return if (isPaused) getString(MultiplatformRes.string.player_service_notification_paused) else null
}
