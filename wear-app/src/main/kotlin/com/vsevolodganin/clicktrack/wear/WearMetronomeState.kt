package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.player.PlaybackState

data class WearMetronomeState(
    val bpm: BeatsPerMinute,
    val beatCount: Int,
    val isPlaying: Boolean,
    val playback: PlaybackState?,
    val isSoundOn: Boolean,
    val isVibrationOn: Boolean,
    val hasAudioOutput: Boolean,
)
