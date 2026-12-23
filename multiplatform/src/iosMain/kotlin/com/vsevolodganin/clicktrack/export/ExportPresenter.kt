package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.utils.uikit.topViewController
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState
import platform.UIKit.UIBackgroundTaskIdentifier
import platform.UIKit.UIBackgroundTaskInvalid
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.popoverPresentationController

interface ExportPresenter {
    val isAppInBackground: Boolean

    fun share(file: NSURL)

    fun saveToFiles(file: NSURL)

    suspend fun <T> keepAppRunning(block: suspend () -> T): T
}

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportPresenterImpl : ExportPresenter {
    private val application get() = UIApplication.sharedApplication

    override val isAppInBackground: Boolean
        get() = application.applicationState == UIApplicationState.UIApplicationStateBackground

    @OptIn(ExperimentalForeignApi::class)
    override fun share(file: NSURL) {
        val presenter = topViewController() ?: return
        val activityViewController = UIActivityViewController(activityItems = listOf(file), applicationActivities = null).apply {
            popoverPresentationController?.apply {
                sourceView = presenter.view
                sourceRect = presenter.view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
                permittedArrowDirections = 0u
            }
        }
        presenter.presentViewController(activityViewController, animated = true, completion = null)
    }

    override fun saveToFiles(file: NSURL) {
        val picker = UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true)
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }

    override suspend fun <T> keepAppRunning(block: suspend () -> T): T {
        var task: UIBackgroundTaskIdentifier = UIBackgroundTaskInvalid

        fun end() {
            if (task != UIBackgroundTaskInvalid) application.endBackgroundTask(task)
            task = UIBackgroundTaskInvalid
        }

        task = application.beginBackgroundTaskWithName(BACKGROUND_TASK_NAME, expirationHandler = ::end)
        return try {
            block()
        } finally {
            end()
        }
    }

    private companion object {
        const val BACKGROUND_TASK_NAME = "ExportToAudioFile"
    }
}
