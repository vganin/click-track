package com.vsevolodganin.clicktrack

import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.feedback.BeatEffects
import kotlinx.coroutines.flow.StateFlow

interface RootViewModel {
    val drawer: DrawerViewModel
    val beatEffects: BeatEffects
    val isScreenKeptOn: StateFlow<Boolean>
    val screens: ScreenStackState
}
