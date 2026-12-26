package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeSharedFiles
import com.vsevolodganin.clicktrack.testutil.FakeSharedFiles.SharedFile
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickTrackSharingTest {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val format = ClickTrackFileFormat()
    private val sharedFiles = FakeSharedFiles()
    private val sharing = ClickTrackSharing(repository, format, sharedFiles, TestStringResolver())

    private fun clickTrack(name: String) = ClickTrack(name, listOf(DefaultCue), loop = false)

    @Test
    fun `given one click track when sharing it then the file has its name without forbidden characters`() = runTest {
        val clickTrack = clickTrack(" AC/DC: \"Live\"\n. ")
        val id = repository.insert(clickTrack)

        sharing.share(listOf(id))

        assertEquals(SharedFile("AC_DC_ _Live__.clicktrack.json", format.encode(listOf(clickTrack))), sharedFiles.shared.value)
    }

    @Test
    fun `given name of only dots when sharing then the file has the default name`() = runTest {
        val id = repository.insert(clickTrack("..."))

        sharing.share(listOf(id))

        assertEquals("Click Track.clicktrack.json", sharedFiles.shared.value?.name)
    }

    @Test
    fun `given several click tracks when sharing some then one file has them in the order of the list`() = runTest {
        val clickTracks = List(3) { clickTrack("$it") }
        val ids = clickTracks.map(repository::insert)

        sharing.share(setOf(ids[2], ids[0]))

        val expected = SharedFile("share_file_name.clicktrack.json", format.encode(listOf(clickTracks[0], clickTracks[2])))
        assertEquals(expected, sharedFiles.shared.value)
    }

    @Test
    fun `given removed click track when sharing it then nothing is shared`() = runTest {
        val id = ClickTrackId.Database(7)

        sharing.share(listOf(id))

        assertNull(sharedFiles.shared.value)
    }
}
