package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CuePosition
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlin.time.Duration

data class WearClickTrackState(
    val clickTrack: ClickTrack,
    val isPlaying: Boolean,
    val playback: PlaybackState?,
    val startCueIndex: Int,
) {
    fun position(): CuePosition? = clickTrack.cueAt(playback?.positionIn(clickTrack) ?: clickTrack.startOfCue(startCueIndex))
}

data class ClickTrackStart(val id: ClickTrackId.Database, val cueIndex: Int, val seekCount: Int)

fun PlaybackState.positionIn(clickTrack: ClickTrack): Duration {
    val duration = clickTrack.durationInTime
    val position = progressIn(duration).realPosition
    if (!clickTrack.loop || !duration.isPositive()) return position
    return duration * (position / duration).mod(1.0)
}
