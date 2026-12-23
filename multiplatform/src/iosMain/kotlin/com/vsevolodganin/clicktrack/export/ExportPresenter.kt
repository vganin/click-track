package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.utils.uikit.keepAppRunning
import com.vsevolodganin.clicktrack.utils.uikit.topViewController
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.popoverPresentationController
import platform.UniformTypeIdentifiers.UTTypeAudio

interface ExportPresenter {
    val isAppInBackground: Boolean

    val hasDynamicIsland: Boolean

    fun share(file: NSURL)

    fun showInFiles(directory: NSURL)

    suspend fun <T> keepAppRunning(block: suspend () -> T): T
}

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportPresenterImpl : ExportPresenter {
    private val application get() = UIApplication.sharedApplication

    override val isAppInBackground: Boolean
        get() = application.applicationState == UIApplicationState.UIApplicationStateBackground

    @OptIn(ExperimentalForeignApi::class)
    override val hasDynamicIsland: Boolean
        get() = topViewController()?.view?.window?.safeAreaInsets?.useContents { maxOf(top, left, right) >= DYNAMIC_ISLAND_INSET } == true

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

    override fun showInFiles(directory: NSURL) {
        val url = NSURLComponents(uRL = directory, resolvingAgainstBaseURL = false).apply { scheme = FILES_APP_SCHEME }.URL
            ?: return showFilePicker(directory)
        application.openURL(url, options = emptyMap<Any?, Any?>()) { isOpened ->
            if (!isOpened) showFilePicker(directory)
        }
    }

    private fun showFilePicker(directory: NSURL) {
        val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeAudio)).apply { directoryURL = directory }
        topViewController()?.presentViewController(picker, animated = true, completion = null)
    }

    override suspend fun <T> keepAppRunning(block: suspend () -> T): T = keepAppRunning(BACKGROUND_TASK_NAME, block)

    private companion object {
        const val DYNAMIC_ISLAND_INSET = 55.0
        const val FILES_APP_SCHEME = "shareddocuments"
        const val BACKGROUND_TASK_NAME = "ExportToAudioFile"
    }
}
