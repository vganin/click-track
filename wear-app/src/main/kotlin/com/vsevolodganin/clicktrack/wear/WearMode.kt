package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId

sealed interface WearMode {
    val playableId: PlayableId
    val key: String

    data object Metronome : WearMode {
        override val playableId = ClickTrackId.Builtin.Metronome
        override val key = "metronome"
    }

    data object Polyrhythm : WearMode {
        override val playableId = TwoLayerPolyrhythmId
        override val key = "polyrhythm"
    }

    data class ClickTrack(override val playableId: ClickTrackId.Database) : WearMode {
        override val key = playableId.value.toString()
    }

    companion object {
        fun fromKey(key: String): WearMode = when (key) {
            Metronome.key -> Metronome
            Polyrhythm.key -> Polyrhythm
            else -> ClickTrack(ClickTrackId.Database(key.toLong()))
        }
    }
}
