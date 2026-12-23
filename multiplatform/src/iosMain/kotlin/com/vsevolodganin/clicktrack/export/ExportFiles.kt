package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSByteCountFormatter
import platform.Foundation.NSByteCountFormatterCountStyleFile
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSFileSystemFreeSize
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL

@OptIn(ExperimentalForeignApi::class)
object ExportFiles {
    private const val EXPORT_DIRECTORY = "export"

    private val root: NSURL
        get() = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(EXPORT_DIRECTORY, isDirectory = true)!!

    fun createDirectory(id: ClickTrackId.Database): NSURL {
        val directory = directory(id)
        NSFileManager.defaultManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
        return directory
    }

    fun remove(id: ClickTrackId.Database) {
        NSFileManager.defaultManager.removeItemAtURL(directory(id), error = null)
    }

    fun removeAll() {
        NSFileManager.defaultManager.removeItemAtURL(root, error = null)
    }

    fun formattedSize(file: NSURL): String {
        val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(file.path!!, error = null)
        val bytes = (attributes?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
        return NSByteCountFormatter.stringFromByteCount(bytes, countStyle = NSByteCountFormatterCountStyleFile)
    }

    fun usableBytes(): Long {
        val attributes = NSFileManager.defaultManager.attributesOfFileSystemForPath(NSTemporaryDirectory(), error = null)
        return (attributes?.get(NSFileSystemFreeSize) as? NSNumber)?.longLongValue ?: Long.MAX_VALUE
    }

    private fun directory(id: ClickTrackId.Database): NSURL {
        return root.URLByAppendingPathComponent(id.value.toString(), isDirectory = true)!!
    }
}
