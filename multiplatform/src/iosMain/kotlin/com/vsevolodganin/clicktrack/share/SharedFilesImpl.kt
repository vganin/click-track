package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.export.ExportPresenter
import com.vsevolodganin.clicktrack.export.INBOX_DIRECTORY
import com.vsevolodganin.clicktrack.utils.log.Logger
import com.vsevolodganin.clicktrack.utils.uikit.DocumentPicker
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileCoordinator
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.writeToURL
import platform.UniformTypeIdentifiers.UTTypeJSON

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class SharedFilesImpl(
    private val importer: ClickTrackImporter,
    private val documentPicker: DocumentPicker,
    private val presenter: ExportPresenter,
    private val logger: Logger,
) : SharedFiles {
    private val scope = MainScope()

    override suspend fun share(name: String, text: String) {
        val file = withContext(Dispatchers.Default) { writeSharedFile(name, text) }
        if (file == null) {
            logger.logError(TAG, "Failed to write a file to share")
            return
        }
        withContext(Dispatchers.Main) { presenter.share(file) }
    }

    override fun choose() {
        scope.launch {
            val file = documentPicker.pick(UTTypeJSON) ?: return@launch
            importer.open { readSharedFile(file) }
        }
    }

    override fun open(uri: String) {
        val file = NSURL.URLWithString(uri) ?: return
        importer.open { readOpenedFile(file) }
    }

    private companion object {
        const val TAG = "SharedFiles"
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun writeSharedFile(name: String, text: String): NSURL? {
    val directory = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent("share", isDirectory = true)!!
    NSFileManager.defaultManager.apply {
        removeItemAtURL(directory, error = null)
        createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
    }
    val file = directory.URLByAppendingPathComponent(name, isDirectory = false)!!
    val data = NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding) ?: return null
    return file.takeIf { data.writeToURL(file, atomically = true) }
}

@OptIn(BetaInteropApi::class)
fun readSharedFile(file: NSURL): SharedFileText {
    val data = NSData.dataWithContentsOfURL(file) ?: return SharedFileText.Unreadable
    if (data.length > ClickTrackFileFormat.MAX_FILE_SIZE.toULong()) return SharedFileText.TooLarge
    val text = NSString.create(data = data, encoding = NSUTF8StringEncoding) ?: return SharedFileText.Unreadable
    return SharedFileText.Text(text.toString())
}

@OptIn(ExperimentalForeignApi::class)
private fun readOpenedFile(file: NSURL): SharedFileText {
    val isAccessGranted = file.startAccessingSecurityScopedResource()
    try {
        var text: SharedFileText = SharedFileText.Unreadable
        NSFileCoordinator(filePresenter = null).coordinateReadingItemAtURL(file, options = 0u, error = null) { readableFile ->
            if (readableFile != null) text = readSharedFile(readableFile)
        }
        return text
    } finally {
        if (isAccessGranted) file.stopAccessingSecurityScopedResource()
        if (isDeliveredCopy(file)) NSFileManager.defaultManager.removeItemAtURL(file, error = null)
    }
}

private fun isDeliveredCopy(file: NSURL): Boolean {
    val documents = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).first() as NSURL
    val inbox = documents.URLByAppendingPathComponent(INBOX_DIRECTORY, isDirectory = true)
    return file.URLByDeletingLastPathComponent?.URLByResolvingSymlinksInPath?.path == inbox?.URLByResolvingSymlinksInPath?.path
}
