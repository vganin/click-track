package com.vsevolodganin.clicktrack.share

import android.app.Activity
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.value.subscribe
import com.arkivanov.essenty.backhandler.BackCallback
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.ScreenStackState
import dev.zacsweers.metro.Inject

@Inject
class OpenedFileBackHandler(
    private val activity: Activity,
    private val componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val stackState: ScreenStackState,
    private val openedClickTracks: OpenedClickTracks,
) {
    fun register() {
        val callback = BackCallback(isEnabled = false, onBack = ::onBack)
        stackState.subscribe(componentContext.lifecycle) { stack ->
            callback.isEnabled = stack.active.configuration == ScreenConfiguration.OpenedFile
        }
        componentContext.backHandler.register(callback)
    }

    private fun onBack() {
        if (openedClickTracks.isFromOtherApp && !activity.moveTaskToBack(false)) activity.finish()
        navigation.navigate { stack -> stack - ScreenConfiguration.OpenedFile }
    }
}
