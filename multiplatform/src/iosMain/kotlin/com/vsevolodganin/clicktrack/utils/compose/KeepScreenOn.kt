package com.vsevolodganin.clicktrack.utils.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.NonRestartableComposable
import platform.UIKit.UIApplication

@Composable
@NonRestartableComposable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        ScreenOnRequests.acquire()
        onDispose(ScreenOnRequests::release)
    }
}

private object ScreenOnRequests {
    private var count = 0

    fun acquire() {
        count += 1
        update()
    }

    fun release() {
        count -= 1
        update()
    }

    private fun update() {
        UIApplication.sharedApplication.idleTimerDisabled = count > 0
    }
}
