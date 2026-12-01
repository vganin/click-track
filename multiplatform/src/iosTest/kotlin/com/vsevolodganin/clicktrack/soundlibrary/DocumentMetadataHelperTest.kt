package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DocumentMetadataHelperTest {
    private val helper = DocumentMetadataHelper(UserSoundFiles())

    @Test
    fun `given existing file when inspecting then it is accessible readable and named`() {
        val uri = writeTemporaryFile("click.wav", byteArrayOf(1)).absoluteString!!

        val metadata = Triple(helper.isAccessible(uri), helper.hasReadPermission(uri), helper.getDisplayName(uri))

        assertEquals(Triple(true, true, "click.wav"), metadata)
    }

    @Test
    fun `given missing file when inspecting then it is neither accessible nor readable`() {
        val uri = temporaryFileUrl("missing.wav").absoluteString!!

        val accessible = helper.isAccessible(uri)

        assertFalse(accessible)
        assertFalse(helper.hasReadPermission(uri))
        assertEquals("missing.wav", helper.getDisplayName(uri))
    }
}
