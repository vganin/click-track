package com.vsevolodganin.clicktrack.polyrhythm

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import kotlinx.coroutines.flow.StateFlow

interface PolyrhythmsViewModel {
    val state: StateFlow<PolyrhythmsState?>

    fun onBackClick()

    fun onTogglePlay()

    fun onBpmChange(bpm: BeatsPerMinute)

    fun onLayer1Change(value: Int)

    fun onLayer2Change(value: Int)

    fun onReset()
}
