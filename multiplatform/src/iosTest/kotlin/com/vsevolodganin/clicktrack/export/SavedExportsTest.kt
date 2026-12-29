package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.dataWithContentsOfURL

@OptIn(ExperimentalForeignApi::class)
class SavedExportsTest {
    private val savedExports = SavedExports(temporaryFileUrl("Documents"))

    @Test
    fun `given free name when saving then the file is moved under its name`() {
        val file = writeTemporaryFile("Northern Lights.m4a", ByteArray(1))

        val saved = savedExports.save(file)

        assertEquals("Northern Lights.m4a", saved.lastPathComponent)
        assertTrue(savedExports.exists(saved))
        assertFalse(savedExports.exists(file))
    }

    @Test
    fun `given taken names when saving then the next free number is used and nothing is overwritten`() {
        val first = savedExports.save(writeTemporaryFile("Song.m4a", ByteArray(1)))
        savedExports.save(writeTemporaryFile("Song.m4a", ByteArray(2)))

        val saved = savedExports.save(writeTemporaryFile("Song.m4a", ByteArray(3)))

        assertEquals("Song 3.m4a", saved.lastPathComponent)
        assertEquals(1uL, NSData.dataWithContentsOfURL(first)?.length)
    }

    @Test
    fun `given name with dots when saving then only the extension is split off`() {
        savedExports.save(writeTemporaryFile("Mr. Blue 1.5.m4a", ByteArray(1)))

        val saved = savedExports.save(writeTemporaryFile("Mr. Blue 1.5.m4a", ByteArray(1)))

        assertEquals("Mr. Blue 1.5 2.m4a", saved.lastPathComponent)
    }

    @Test
    fun `given no saved exports when checking for them then there are none`() {
        val folder = savedExports

        val isEmpty = folder.isEmpty()

        assertTrue(isEmpty)
    }

    @Test
    fun `given only the system folder for opened files when checking for exports then there are none`() {
        NSFileManager.defaultManager.createDirectoryAtURL(
            savedExports.directory.URLByAppendingPathComponent(INBOX_DIRECTORY, isDirectory = true)!!,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )

        val isEmpty = savedExports.isEmpty()

        assertTrue(isEmpty)
    }

    @Test
    fun `given saved export when checking for them then there are some`() {
        savedExports.save(writeTemporaryFile("Song.m4a", ByteArray(1)))

        val isEmpty = savedExports.isEmpty()

        assertFalse(isEmpty)
    }

    @Test
    fun `given file that does not exist when saving then it fails and saves nothing`() {
        val file = temporaryFileUrl("Song.m4a")

        assertFailsWith<IllegalStateException> { savedExports.save(file) }

        assertNull(savedExports.find("Song.m4a"))
    }
}
