package com.vsevolodganin.clicktrack.drawer

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface DrawerViewModel {
    val state: StateFlow<DrawerState>
    val messages: Flow<DrawerMessage>

    fun navigateToMetronome()

    fun navigateToTraining()

    fun navigateToPolyrhythms()

    fun navigateToSoundLibrary()

    fun openExports()

    fun navigateToSettings()

    fun navigateToAbout()

    fun openDrawer()

    fun closeDrawer()
}
