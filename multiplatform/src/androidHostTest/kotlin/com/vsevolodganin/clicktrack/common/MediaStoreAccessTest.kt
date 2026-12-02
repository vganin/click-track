package com.vsevolodganin.clicktrack.common

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.ByteArrayOutputStream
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
    private val access = MediaStoreAccess(resolver)

    private fun file() = temporaryFolder.newFile("track.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }

    @Test
    fun `given audio file when adding it then content is copied to pending music entry`() {
        val file = file()

        val uri = access.addAudioFile(file)

        assertEquals(accessUri, uri)
        assertEquals(listOf<Byte>(1, 2, 3), output.toByteArray().toList())
        assertEquals("track.m4a", inserted.getAsString(MediaStore.Audio.Media.DISPLAY_NAME))
        assertEquals("Music/ClickTrack", inserted.getAsString(MediaStore.Audio.Media.RELATIVE_PATH))
        verify { resolver.update(accessUri, match { it.getAsInteger(MediaStore.Audio.Media.IS_PENDING) == 0 }, null, null) }
    }

    @Test
    @Config(sdk = [28])
    fun `given old android when adding audio file then it is placed into public music directory`() {
        val file = file()

        access.addAudioFile(file)

        assertEquals(true, inserted.getAsString(MediaStore.Audio.Media.DATA).endsWith("Music/track.m4a"))
        verify(exactly = 0) { resolver.update(any(), any(), any(), any()) }
    }

    @Test
    fun `given media store rejecting insert when adding audio file then null is returned`() {
        every { resolver.insert(any(), any()) } returns null

        val uri = access.addAudioFile(file())

        assertNull(uri)
    }
}
