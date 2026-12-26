package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedFilesTest {
    @Test
    fun `given text when writing a file to share then it has the name and the same text`() {
        val text = "{\"name\": \"Песня 🥁\"}"

        val file = writeSharedFile("Песня.json", text)!!

        assertEquals("Песня.json", file.lastPathComponent)
        assertEquals(text, readSharedFile(file))
    }

    @Test
    fun `given files that cannot be read when reading then there is no text`() {
        val files = listOf(
            temporaryFileUrl("Missing.json"),
            writeTemporaryFile("Large.json", ByteArray(ClickTrackFileFormat.MAX_FILE_SIZE + 1) { 32 }),
        )

        val texts = files.map(::readSharedFile)

        texts.forEach(::assertNull)
    }
}
