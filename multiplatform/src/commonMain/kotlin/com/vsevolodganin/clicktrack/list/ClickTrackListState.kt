package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.player.PlaybackState
import kotlinx.serialization.Serializable

@Serializable
data class ClickTrackListState(
    val items: List<ClickTrackWithDatabaseId>,
    val metronome: MetronomeShortcutState? = null,
    val playback: PlaybackState? = null,
)

@Serializable
data class MetronomeShortcutState(
    val mode: MetronomeShortcutMode,
    val bpm: BeatsPerMinute,
    val timeSignature: TimeSignature,
    val accents: List<BeatAccent>,
    val progress: PlayProgress?,
)

val MetronomeShortcutState.isPlaying: Boolean get() = progress != null
val MetronomeShortcutState.isVisible: Boolean get() = mode != MetronomeShortcutMode.HIDDEN
val MetronomeShortcutState.isExpanded: Boolean get() = mode == MetronomeShortcutMode.EXPANDED
