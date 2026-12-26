package com.vsevolodganin.clicktrack

import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.feedback.BeatEffects

interface RootViewModel {
    val drawer: DrawerViewModel
    val beatEffects: BeatEffects
    val screens: ScreenStackState
}
