package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
@SingleIn(ApplicationScope::class)
@Inject
class UserSoundFiles {
    private val fileManager = NSFileManager.defaultManager

    private val baseDirectory: NSURL by lazy {
        fileManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )!!
    }

    fun import(file: NSURL): String? {
        val fileName = file.lastPathComponent ?: return null
        val relativePath = "$DIRECTORY/${NSUUID().UUIDString}/$fileName"
        val destination = baseDirectory.URLByAppendingPathComponent(relativePath) ?: return null
        val destinationDirectory = destination.URLByDeletingLastPathComponent ?: return null
        val isMoved =
            fileManager.createDirectoryAtURL(destinationDirectory, withIntermediateDirectories = true, attributes = null, error = null) &&
                fileManager.moveItemAtURL(file, toURL = destination, error = null)
        return if (isMoved) relativePath else null
    }

    fun resolve(uri: String): NSURL? {
        return if (uri.startsWith("$DIRECTORY/")) {
            baseDirectory.URLByAppendingPathComponent(uri)
        } else {
            NSURL.URLWithString(uri)
        }
    }

    fun removeUnreferenced(referencedUris: Set<String>) {
        val directory = baseDirectory.URLByAppendingPathComponent(DIRECTORY) ?: return
        val importDirectories = fileManager.contentsOfDirectoryAtURL(
            url = directory,
            includingPropertiesForKeys = null,
            options = 0uL,
            error = null,
        ).orEmpty().filterIsInstance<NSURL>()
        val referencedImportDirectories = referencedUris
            .filter { it.startsWith("$DIRECTORY/") }
            .map { it.split('/')[1] }
            .toSet()
        importDirectories
            .filter { it.lastPathComponent !in referencedImportDirectories }
            .forEach { fileManager.removeItemAtURL(it, error = null) }
    }

    private companion object {
        const val DIRECTORY = "sounds"
    }
}
