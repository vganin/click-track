package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickTrackImporterTest : MainDispatcherTest() {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val format = ClickTrackFileFormat()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val inAppExport = FakeInAppExport()
    private val importer = ClickTrackImporter(TestComponentContext().context, repository, format, navigation.navigation, inAppExport)

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = true)

    private suspend fun import(text: String?): ImportMessage {
        importer.import { text }
        return importer.messages.first()
    }

    private suspend fun stored() = repository.getAll().first().map { it.value }

    @Test
    fun `given file with one click track when importing then it is added and opened`() = runTest {
        inAppExport.openSheet(ClickTrackId.Database(9))

        val message = import(format.encode(listOf(first)))

        assertEquals(ImportMessage.Added(listOf("First")), message)
        assertEquals(listOf(first), stored())
        val id = repository.getAll().first().single().id
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
        assertNull(inAppExport.openedSheet.value)
    }

    @Test
    fun `given file with several click tracks when importing then new ones are added and the list is shown`() = runTest {
        repository.insert(first)

        val message = import(format.encode(listOf(first, second, second)))

        assertEquals(ImportMessage.Added(listOf("Second")), message)
        assertEquals(listOf(first, second), stored())
        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given stored click track when importing the same one then the stored one is opened`() = runTest {
        val id = repository.insert(first)

        val message = import(format.encode(listOf(first)))

        assertEquals(ImportMessage.AlreadyAdded(listOf("First")), message)
        assertEquals(listOf(first), stored())
        assertEquals(ScreenConfiguration.PlayClickTrack(id), navigation.stack.last())
    }

    @Test
    fun `given files that cannot be opened when importing then the reason is reported and nothing changes`() = runTest {
        val texts = listOf(null, "not json", """{"format":"click-track","version":2}""")

        val messages = texts.map { import(it) }

        assertEquals(listOf(ImportMessage.InvalidFile, ImportMessage.InvalidFile, ImportMessage.FileFromNewerVersion), messages)
        assertEquals(emptyList(), stored())
        assertEquals(ScreenConfiguration.About, navigation.stack.last())
    }
}
