package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.player.PlaybackState

data class WearPolyrhythmState(
    val polyrhythm: TwoLayerPolyrhythm,
    val isPlaying: Boolean,
    val playback: PlaybackState?,
)
