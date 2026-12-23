package com.vsevolodganin.clicktrack.utils.uikit

import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid

suspend fun <T> keepAppRunning(taskName: String, block: suspend () -> T): T {
    val application = UIApplication.sharedApplication
    var task: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

    fun end() {
        if (task != UIBackgroundTaskInvalid) application.endBackgroundTask(task)
        task = UIBackgroundTaskInvalid
    }

    task = application.beginBackgroundTaskWithName(taskName, expirationHandler = ::end)
    return try {
        block()
    } finally {
        end()
    }
}
