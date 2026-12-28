package com.vsevolodganin.clicktrack.share

import com.arkivanov.decompose.router.stack.navigate
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.awaitValue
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
    private val openedClickTracks = OpenedClickTracks()
    private val importer = ClickTrackImporter(
        lifecycleOwner = TestComponentContext().context,
        clickTrackRepository = repository,
        openedClickTracks = openedClickTracks,
        fileFormat = format,
        navigation = navigation.navigation,
        inAppExport = inAppExport,
    )

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = true)
    private val third = ClickTrack("Third", listOf(DefaultCue), loop = false)

    private fun open(vararg clickTracks: ClickTrack) = importer.open { SharedFileText.Text(format.encode(clickTracks.toList())) }

    private suspend fun opened(): List<ClickTrack> = openedClickTracks.items.awaitValue { it.isNotEmpty() }.map { it.value }

    private suspend fun stored() = repository.getAll().first().map { it.value }

    @Test
    fun `given file with new click tracks when opening then they are shown and nothing is stored`() = runTest {
        inAppExport.openSheet(ClickTrackId.Database(9))
        repository.insert(first)

        open(first, second)

        assertEquals(listOf(first, second), opened())
        assertEquals(listOf(first), stored())
        navigation.stackFlow.awaitValue { it.last() == ScreenConfiguration.OpenedFile }
        assertNull(inAppExport.openedSheet.value)
    }

    @Test
    fun `given opened click track when saving then it is stored and its screen is shown`() = runTest {
        open(first)
        opened()

        importer.save()

        assertEquals(ImportMessage(listOf("First")), importer.messages.first())
        assertEquals(listOf(first), stored())
        val id = repository.getAll().first().single().id
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)), navigation.stack)
    }

    @Test
    fun `given several selected click tracks when saving then only they are stored and the list is shown`() = runTest {
        repository.insert(first)
        open(first, second, third)
        opened()
        openedClickTracks.toggleSelection(openedClickTracks.items.value.last().id)

        importer.save()

        assertEquals(ImportMessage(listOf("First", "Second")), importer.messages.first())
        assertEquals(listOf(first, first, second), stored())
        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given open editor when saving several click tracks then only the file is closed`() = runTest {
        val edit = ScreenConfiguration.EditClickTrack(ClickTrackId.Database(4))
        navigation.navigation.navigate { listOf(ScreenConfiguration.ClickTrackList, edit) }
        open(first, second)
        navigation.stackFlow.awaitValue { it.last() == ScreenConfiguration.OpenedFile }

        importer.save()

        importer.messages.first()
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, edit), navigation.stack)
    }

    @Test
    fun `given stored click track when opening a file with it then it is still shown and nothing is stored`() = runTest {
        repository.insert(first)

        open(first)

        assertEquals(listOf(first), opened())
        navigation.stackFlow.awaitValue { it.last() == ScreenConfiguration.OpenedFile }
        assertEquals(listOf(first), stored())
    }

    @Test
    fun `given files that cannot be opened when opening then the reason is reported and nothing changes`() = runTest {
        val errors = mapOf(
            SharedFileText.Unreadable to ClickTrackFileError.Unreadable,
            SharedFileText.TooLarge to ClickTrackFileError.TooLarge,
            SharedFileText.Text("{}") to ClickTrackFileError.NoClickTracks,
        )

        val reported = errors.keys.associateWith {
            importer.open { it }
            importer.error.awaitValue { error -> error != null }.also { importer.onErrorDismiss() }
        }

        assertEquals<Map<SharedFileText, ClickTrackFileError?>>(errors, reported)
        assertNull(importer.error.value)
        assertEquals(emptyList(), stored())
        assertEquals(ScreenConfiguration.About, navigation.stack.last())
    }
}
