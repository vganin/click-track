package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId

enum class WearMode(val playableId: PlayableId) {
    METRONOME(ClickTrackId.Builtin.Metronome),
    POLYRHYTHM(TwoLayerPolyrhythmId),
}
