package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import kotlinx.serialization.Serializable

@Serializable
data class MetronomeState(
    val bpm: BeatsPerMinute,
    val pattern: NotePattern,
    val timeSignature: TimeSignature,
    val isPlaying: Boolean,
    val progress: PlayProgress?,
    val areOptionsExpanded: Boolean,
    val accents: List<BeatAccent> = emptyList(),
    val canReset: Boolean = false,
    val isAccentHintVisible: Boolean = false,
    val isWheelHintNeeded: Boolean = false,
)
