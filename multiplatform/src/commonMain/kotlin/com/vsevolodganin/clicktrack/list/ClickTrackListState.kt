package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import kotlinx.serialization.Serializable

@Serializable
data class ClickTrackListState(
    val items: List<ClickTrackWithDatabaseId>,
    val isLoading: Boolean = false,
)

sealed interface ClickTrackListMessage {
    data class Removed(val names: List<String>) : ClickTrackListMessage

    data class Moved(val count: Int) : ClickTrackListMessage
}

sealed interface DockState {
    val progress: PlayProgress?

    data class Metronome(
        val bpm: BeatsPerMinute,
        val timeSignature: TimeSignature,
        val accents: List<BeatAccent>,
        override val progress: PlayProgress?,
    ) : DockState

    data class ClickTrack(
        val clickTrack: ClickTrackWithDatabaseId,
        override val progress: PlayProgress,
    ) : DockState

    data class Polyrhythm(
        val polyrhythm: TwoLayerPolyrhythm,
        override val progress: PlayProgress,
    ) : DockState
}

val DockState.isSounding: Boolean get() = progress?.isPaused == false

fun DockState?.progressOf(id: ClickTrackId.Database): PlayProgress? {
    return (this as? DockState.ClickTrack)?.takeIf { it.clickTrack.id == id }?.progress
}
