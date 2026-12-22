package com.vsevolodganin.clicktrack.common

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.robolectric.annotation.Config

class MediaStoreAccessTest : PlatformTest() {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val accessUri = Uri.parse("content://media/external/audio/media/1")
    private val output = ByteArrayOutputStream()
    private lateinit var inserted: ContentValues
    private val resolver = mockk<ContentResolver>(relaxed = true) {
        every { insert(any(), any()) } answers {
            inserted = ContentValues(secondArg<ContentValues>())
            accessUri
        }
        every { openOutputStream(accessUri) } returns output
    }
    private val access = MediaStoreAccess(resolver, mockk(relaxed = true))

    private fun file() = temporaryFolder.newFile("temporary.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }

    @Test
    fun `given audio file when adding it then content is copied to pending music entry`() {
        val file = file()

        val uri = access.addAudioFile(file, "Track")

        assertEquals(accessUri, uri)
        assertEquals(listOf<Byte>(1, 2, 3), output.toByteArray().toList())
        assertEquals("Track.m4a", inserted.getAsString(MediaStore.Audio.Media.DISPLAY_NAME))
        assertEquals("Music/ClickTrack", inserted.getAsString(MediaStore.Audio.Media.RELATIVE_PATH))
        verify { resolver.update(accessUri, match { it.getAsInteger(MediaStore.Audio.Media.IS_PENDING) == 0 }, null, null) }
    }

    @Test
    @Config(sdk = [28])
    fun `given old android when adding audio file then it is placed into public music directory`() {
        val file = file()

        access.addAudioFile(file, "Track")

        assertEquals(true, inserted.getAsString(MediaStore.Audio.Media.DATA).endsWith("Music/Track.m4a"))
        verify(exactly = 0) { resolver.update(any(), any(), any(), any()) }
    }

    @Test
    fun `given media store rejecting insert when adding audio file then null is returned`() {
        every { resolver.insert(any(), any()) } returns null

        val uri = access.addAudioFile(file(), "Track")

        assertNull(uri)
    }

    @Test
    fun `given name with forbidden characters when adding audio file then they are replaced`() {
        val name = " ..AC/DC: Back in Black? "

        access.addAudioFile(file(), name)

        assertEquals("AC_DC_ Back in Black_.m4a", inserted.getAsString(MediaStore.Audio.Media.DISPLAY_NAME))
    }

    @Test
    fun `given blank name when adding audio file then default name is used`() {
        val name = " "

        access.addAudioFile(file(), name)

        assertEquals("Click Track.m4a", inserted.getAsString(MediaStore.Audio.Media.DISPLAY_NAME))
    }

    @Test
    @Config(sdk = [28])
    fun `given old android and file with same name when adding audio file then it gets a number`() {
        val directory = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).apply { mkdirs() }
        directory.resolve("Track.m4a").writeText("taken")

        access.addAudioFile(file(), "Track")

        assertEquals("Track (1).m4a", inserted.getAsString(MediaStore.Audio.Media.DISPLAY_NAME))
        assertEquals(true, inserted.getAsString(MediaStore.Audio.Media.DATA).endsWith("Music/Track (1).m4a"))
    }

    @Test
    fun `given media store without output when adding audio file then entry is removed and null is returned`() {
        every { resolver.openOutputStream(accessUri) } returns null

        val uri = access.addAudioFile(file(), "Track")

        assertNull(uri)
        verify { resolver.delete(accessUri, null, null) }
    }

    @Test
    fun `given failing write when adding audio file then entry is removed and null is returned`() {
        every { resolver.openOutputStream(accessUri) } returns object : OutputStream() {
            override fun write(b: Int) = throw IOException("No space left on device")
        }

        val uri = access.addAudioFile(file(), "Track")

        assertNull(uri)
        verify { resolver.delete(accessUri, null, null) }
    }
}
