package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import platform.Foundation.NSFileManager
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserSoundFilesTest {
    private val userSoundFiles = UserSoundFiles()
    private val fileManager = NSFileManager.defaultManager

    @AfterTest
    fun tearDown() {
        userSoundFiles.removeUnreferenced(emptySet())
    }

    @Test
    fun `given picked file when importing then it is moved under relative sounds path`() {
        val picked = writeTemporaryFile("click.wav", byteArrayOf(1, 2, 3))

        val uri = assertNotNull(userSoundFiles.import(picked))

        assertTrue(uri.startsWith("sounds/") && uri.endsWith("/click.wav"))
        assertTrue(fileManager.fileExistsAtPath(userSoundFiles.resolve(uri)!!.path!!))
        assertFalse(fileManager.fileExistsAtPath(picked.path!!))
    }

    @Test
    fun `given missing file when importing then nothing is imported`() {
        val missing = temporaryFileUrl("missing.wav")

        val uri = userSoundFiles.import(missing)

        assertNull(uri)
    }

    @Test
    fun `given absolute uri when resolving then it is used as is`() {
        val uri = "file:///tmp/click.wav"

        val resolved = userSoundFiles.resolve(uri)

        assertEquals(uri, resolved?.absoluteString)
    }

    @Test
    fun `given imported files when removing unreferenced then only referenced files remain`() {
        val kept = userSoundFiles.import(writeTemporaryFile("kept.wav", byteArrayOf(1)))!!
        val removed = userSoundFiles.import(writeTemporaryFile("removed.wav", byteArrayOf(1)))!!

        userSoundFiles.removeUnreferenced(setOf(kept, "file:///tmp/other.wav"))

        assertTrue(fileManager.fileExistsAtPath(userSoundFiles.resolve(kept)!!.path!!))
        assertFalse(fileManager.fileExistsAtPath(userSoundFiles.resolve(removed)!!.path!!))
    }
}
