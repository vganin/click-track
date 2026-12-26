package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.player.PlaybackState

data class WearMetronomeState(
    val bpm: BeatsPerMinute,
    val timeSignature: TimeSignature,
    val pattern: NotePattern,
    val isPlaying: Boolean,
    val playback: PlaybackState?,
    val soundsId: ClickSoundsId,
    val isSoundOn: Boolean,
    val isVibrationOn: Boolean,
    val hasAudioOutput: Boolean,
)
