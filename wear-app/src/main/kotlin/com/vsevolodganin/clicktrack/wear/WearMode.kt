package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR

sealed interface WearMode {
    val playableId: PlayableId
    val key: String
    val stopIcon: Int get() = SharedR.drawable.ic_notification_stop
    val stopLabel: Int get() = R.string.wear_stop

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
        override val stopIcon = SharedR.drawable.ic_notification_pause
        override val stopLabel = R.string.wear_pause
    }

    companion object {
        fun fromKey(key: String): WearMode = when (key) {
            Metronome.key -> Metronome
            Polyrhythm.key -> Polyrhythm
            else -> ClickTrack(ClickTrackId.Database(key.toLong()))
        }
    }
}
