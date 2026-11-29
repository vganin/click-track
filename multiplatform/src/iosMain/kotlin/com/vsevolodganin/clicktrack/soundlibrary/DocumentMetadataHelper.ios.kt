package com.vsevolodganin.clicktrack.soundlibrary

import dev.zacsweers.metro.Inject
import platform.Foundation.NSFileManager

@Inject
actual class DocumentMetadataHelper(
    private val userSoundFiles: UserSoundFiles,
) {

    actual fun isAccessible(uri: String): Boolean {
        val path = userSoundFiles.resolve(uri)?.path ?: return false
        return NSFileManager.defaultManager.fileExistsAtPath(path)
    }

    actual fun hasReadPermission(uri: String): Boolean {
        val path = userSoundFiles.resolve(uri)?.path ?: return false
        return NSFileManager.defaultManager.isReadableFileAtPath(path)
    }

    actual fun getDisplayName(uri: String): String? {
        return userSoundFiles.resolve(uri)?.lastPathComponent
    }
}
