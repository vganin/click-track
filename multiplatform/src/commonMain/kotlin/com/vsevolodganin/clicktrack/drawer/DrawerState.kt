package com.vsevolodganin.clicktrack.drawer

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm

data class DrawerState(
    val isOpened: Boolean,
    val selectedItem: SelectedItem?,
    val metronomeBpm: BeatsPerMinute? = null,
    val polyrhythm: TwoLayerPolyrhythm? = null,
    val soundsId: ClickSoundsId? = null,
    val hasExports: Boolean? = null,
) {
    enum class SelectedItem {
        METRONOME,
        TRAINING,
        SETTINGS,
        SOUND_LIBRARY,
        ABOUT,
        POLYRHYTHMS,
    }
}
