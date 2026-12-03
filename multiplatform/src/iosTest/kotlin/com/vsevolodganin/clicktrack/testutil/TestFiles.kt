@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.vsevolodganin.clicktrack.testutil

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.Foundation.writeToURL

fun temporaryFileUrl(name: String): NSURL {
    val directory = NSURL.fileURLWithPath(NSTemporaryDirectory()).URLByAppendingPathComponent(NSUUID().UUIDString, isDirectory = true)!!
    NSFileManager.defaultManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
    return directory.URLByAppendingPathComponent(name)!!
}

fun writeTemporaryFile(name: String, bytes: ByteArray): NSURL = temporaryFileUrl(name).also {
    bytes.toNSData().writeToURL(it, atomically = true)
}

fun writeTemporaryWav(name: String, samples: ShortArray, sampleRate: Int, channelCount: Int): NSURL {
    val dataSize = samples.size * 2
    val bytes = ByteArray(44 + dataSize)
    fun putAscii(offset: Int, text: String) = text.forEachIndexed { index, char -> bytes[offset + index] = char.code.toByte() }
    fun putInt(offset: Int, value: Int, size: Int) = repeat(size) { bytes[offset + it] = (value shr (8 * it)).toByte() }
    putAscii(0, "RIFF")
    putInt(4, 36 + dataSize, 4)
    putAscii(8, "WAVE")
    putAscii(12, "fmt ")
    putInt(16, 16, 4)
    putInt(20, 1, 2)
    putInt(22, channelCount, 2)
    putInt(24, sampleRate, 4)
    putInt(28, sampleRate * channelCount * 2, 4)
    putInt(32, channelCount * 2, 2)
    putInt(34, 16, 2)
    putAscii(36, "data")
    putInt(40, dataSize, 4)
    samples.forEachIndexed { index, sample -> putInt(44 + index * 2, sample.toInt(), 2) }
    return writeTemporaryFile(name, bytes)
}

@OptIn(BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
