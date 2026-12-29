package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSDirectoryEnumerationSkipsHiddenFiles
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
@SingleIn(MainControllerScope::class)
class SavedExports(val directory: NSURL) {
    private val fileManager = NSFileManager.defaultManager

    @Inject
    constructor() : this(NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).first() as NSURL)

    fun save(file: NSURL): NSURL {
        fileManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
        val target = freeUrl(file)
        memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            check(fileManager.moveItemAtURL(file, toURL = target, error = error.ptr)) {
                "Failed to save the export: ${error.value?.localizedDescription}"
            }
        }
        return target
    }

    fun isEmpty(): Boolean = fileManager.contentsOfDirectoryAtURL(
        directory,
        includingPropertiesForKeys = null,
        options = NSDirectoryEnumerationSkipsHiddenFiles,
        error = null,
    ).orEmpty().none { (it as NSURL).lastPathComponent != INBOX_DIRECTORY }

    fun find(fileName: String): NSURL? = url(fileName).takeIf(::exists)

    fun exists(file: NSURL): Boolean = fileManager.fileExistsAtPath(file.path!!)

    private fun freeUrl(file: NSURL): NSURL {
        val name = file.URLByDeletingPathExtension!!.lastPathComponent!!
        val extension = file.pathExtension
        return generateSequence(1) { it + 1 }
            .map { number -> url(if (number == 1) "$name.$extension" else "$name $number.$extension") }
            .first { !exists(it) }
    }

    private fun url(fileName: String): NSURL = directory.URLByAppendingPathComponent(fileName, isDirectory = false)!!
}

const val INBOX_DIRECTORY = "Inbox"
