package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedFilesTest {
    @Test
    fun `given text when writing a file to share then it has the name and the same text`() {
        val text = "{\"name\": \"Песня 🥁\"}"

        val file = writeSharedFile("Песня.clicktrack.json", text)!!

        assertEquals("Песня.clicktrack.json", file.lastPathComponent)
        assertEquals(SharedFileText.Text(text), readSharedFile(file))
    }

    @Test
    fun `given files that cannot be read when reading then the reason is known`() {
        val files = listOf(
            temporaryFileUrl("Missing.json"),
            writeTemporaryFile("Large.json", ByteArray(ClickTrackFileFormat.MAX_FILE_SIZE + 1) { 32 }),
        )

        val texts = files.map(::readSharedFile)

        assertEquals(listOf(SharedFileText.Unreadable, SharedFileText.TooLarge), texts)
    }
}
