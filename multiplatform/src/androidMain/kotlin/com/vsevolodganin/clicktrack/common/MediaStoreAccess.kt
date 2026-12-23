package com.vsevolodganin.clicktrack.common

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import java.io.File

@Inject
class MediaStoreAccess(
    private val resolver: ContentResolver,
    private val logger: Logger,
) {
    fun mayHaveAudioFiles(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true

        return try {
            resolver.query(
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                arrayOf(MediaStore.Audio.Media._ID),
                "${MediaStore.Audio.Media.RELATIVE_PATH} = ?",
                arrayOf("$audioFolder${File.separator}"),
                null,
            )?.use { it.count > 0 } ?: true
        } catch (e: Exception) {
            logger.logError(TAG, "Failed to look for audio files", e)
            true
        }
    }

    fun hasAudioFile(uri: Uri): Boolean = try {
        resolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (e: Exception) {
        logger.logError(TAG, "Failed to open audio file", e)
        false
    }

    fun addAudioFile(file: File, name: String): Uri? {
        val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val baseName = name.toFileName()

        val fileDetails = ContentValues().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "$baseName.${file.extension}")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
                put(MediaStore.Audio.Media.RELATIVE_PATH, audioFolder)
            } else {
                // Workarounds NullPointerException in MediaProvider on some older Androids: https://stackoverflow.com/a/72678037/4707823
                val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val targetFile = directory.unusedFile(baseName, file.extension)
                put(MediaStore.Audio.Media.DISPLAY_NAME, targetFile.name)
                put(MediaStore.Audio.Media.DATA, targetFile.absolutePath)
            }
        }

        val accessUri = try {
            resolver.insert(audioCollection, fileDetails)
        } catch (e: Exception) {
            logger.logError(TAG, "Failed to add audio file", e)
            null
        } ?: return null

        return try {
            checkNotNull(resolver.openOutputStream(accessUri)).use { output ->
                file.inputStream().use { input -> input.copyTo(output) }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                resolver.update(accessUri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
            }

            accessUri
        } catch (e: Exception) {
            logger.logError(TAG, "Failed to write audio file", e)
            resolver.delete(accessUri, null, null)
            null
        }
    }

    private fun String.toFileName(): String {
        return replace(FORBIDDEN_FILE_NAME_CHARACTERS, "_")
            .take(MAX_FILE_NAME_LENGTH)
            .trimEnd { it.isHighSurrogate() || it.isWhitespace() || it == '.' }
            .trimStart { it.isWhitespace() || it == '.' }
            .ifEmpty { DEFAULT_FILE_NAME }
    }

    private fun File.unusedFile(baseName: String, extension: String): File {
        return generateSequence(0) { it + 1 }
            .map { index -> resolve(if (index == 0) "$baseName.$extension" else "$baseName ($index).$extension") }
            .first { !it.exists() }
    }

    private companion object {
        const val TAG = "MediaStoreAccess"
        const val DEFAULT_FILE_NAME = "Click Track"
        const val MAX_FILE_NAME_LENGTH = 80
        val FORBIDDEN_FILE_NAME_CHARACTERS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    }
}

val audioFolder: String
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        "${Environment.DIRECTORY_MUSIC}${File.separator}$CATEGORY_NAME"
    } else {
        Environment.DIRECTORY_MUSIC
    }

private const val CATEGORY_NAME = "ClickTrack"
