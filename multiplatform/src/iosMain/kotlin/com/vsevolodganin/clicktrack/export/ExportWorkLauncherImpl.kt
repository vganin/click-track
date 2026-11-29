package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
import platform.UIKit.UIViewController
import platform.UIKit.popoverPresentationController

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class ExportWorkLauncherImpl(
    private val clickTrackRepository: ClickTrackRepository,
    private val exportToAudioFile: ExportToAudioFile,
) : ExportWorkLauncher {
    private val scope = MainScope()
    private val jobs = mutableMapOf<ClickTrackId.Database, Job>()

    override suspend fun launchExportToAudioFile(clickTrackId: ClickTrackId.Database) {
        scope.launch {
            jobs.remove(clickTrackId)?.cancel()
            val job = launch(start = CoroutineStart.LAZY) {
                export(clickTrackId)
            }
            jobs[clickTrackId] = job
            job.invokeOnCompletion {
                if (jobs[clickTrackId] === job) jobs.remove(clickTrackId)
            }
            job.start()
        }
    }

    override fun stopExportToAudioFile(clickTrackId: ClickTrackId.Database) {
        scope.launch {
            jobs.remove(clickTrackId)?.cancel()
        }
    }

    private suspend fun export(clickTrackId: ClickTrackId.Database) {
        val clickTrack = clickTrackRepository.getById(clickTrackId).firstOrNull() ?: return
        val application = UIApplication.sharedApplication
        val backgroundTask = application.beginBackgroundTaskWithName(BACKGROUND_TASK_NAME) {
            stopExportToAudioFile(clickTrackId)
        }
        try {
            val file = exportToAudioFile.export(clickTrack.value) ?: return
            share(file)
        } finally {
            if (backgroundTask != UIBackgroundTaskInvalid) {
                application.endBackgroundTask(backgroundTask)
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun share(file: NSURL) {
        val presenter = topViewController() ?: run {
            NSFileManager.defaultManager.removeItemAtURL(file, error = null)
            return
        }
        val activityViewController = UIActivityViewController(activityItems = listOf(file), applicationActivities = null).apply {
            completionWithItemsHandler = { _, _, _, _ ->
                NSFileManager.defaultManager.removeItemAtURL(file, error = null)
            }
            popoverPresentationController?.apply {
                sourceView = presenter.view
                sourceRect = presenter.view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 0.0, 0.0) }
                permittedArrowDirections = 0u
            }
        }
        presenter.presentViewController(activityViewController, animated = true, completion = null)
    }

    private fun topViewController(): UIViewController? {
        var viewController = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return null
        while (true) {
            viewController = viewController.presentedViewController ?: return viewController
        }
    }

    private companion object {
        const val BACKGROUND_TASK_NAME = "ExportToAudioFile"
    }
}
