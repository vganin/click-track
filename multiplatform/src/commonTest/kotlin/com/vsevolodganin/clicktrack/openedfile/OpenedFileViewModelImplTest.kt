package com.vsevolodganin.clicktrack.openedfile

import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.share.ClickTrackFileFormat
import com.vsevolodganin.clicktrack.share.ClickTrackImporter
import com.vsevolodganin.clicktrack.share.OpenedClickTracks
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakeInAppExport
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class OpenedFileViewModelImplTest : MainDispatcherTest() {
    private val openedClickTracks = OpenedClickTracks()
    private val playerServiceAccess = FakePlayerServiceAccess()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.OpenedFile))
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val componentContext = TestComponentContext()
    private val instanceKeeper = InstanceKeeperDispatcher()
    private val importer = ClickTrackImporter(
        lifecycleOwner = componentContext.context,
        clickTrackRepository = repository,
        openedClickTracks = openedClickTracks,
        fileFormat = ClickTrackFileFormat(),
        navigation = navigation.navigation,
        inAppExport = FakeInAppExport(),
    )

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = true)

    private fun viewModel() = OpenedFileViewModelImpl(
        componentContext = DefaultComponentContext(lifecycle = componentContext.lifecycle, instanceKeeper = instanceKeeper),
        navigation = navigation.navigation,
        openedClickTracks = openedClickTracks,
        playerServiceAccess = playerServiceAccess,
        importer = importer,
        clickTrackRepository = repository,
    )

    @Test
    fun `given opened file when one of its click tracks is playing then the progress is shown on it`() = runTest {
        openedClickTracks.open(listOf(first, second))
        val (firstId, secondId) = openedClickTracks.items.value.map { it.id }
        val progress = PlayProgress(1.seconds, isPaused = true)
        val viewModel = viewModel()

        playerServiceAccess.playbackState.value = PlaybackState(secondId, progress)

        val state = viewModel.state.awaitValue { state -> state.items.any { it.progress != null } }
        assertEquals(
            listOf(OpenedFileState.Item(firstId, first, progress = null), OpenedFileState.Item(secondId, second, progress)),
            state.items,
        )
    }

    @Test
    fun `given opened click track when toggling its playback then it starts and pauses and resumes`() = runTest {
        openedClickTracks.open(listOf(first))
        val id = openedClickTracks.items.value.single().id
        val viewModel = viewModel()

        viewModel.onItemTogglePlay(id)
        for (isPaused in listOf(false, true)) {
            playerServiceAccess.playbackState.value = PlaybackState(id, PlayProgress(1.seconds, isPaused))
            viewModel.state.awaitValue { it.items.single().progress?.isPaused == isPaused }
            viewModel.onItemTogglePlay(id)
        }

        val expected = listOf(
            FakePlayerServiceAccess.Call.Start(id, atProgress = null, soundsId = null),
            FakePlayerServiceAccess.Call.Pause,
            FakePlayerServiceAccess.Call.Resume,
        )
        assertEquals(expected, playerServiceAccess.calls)
    }

    @Test
    fun `given file forgotten after a restart when creating the screen then it closes itself`() = runTest {
        openedClickTracks.close()

        viewModel()

        navigation.stackFlow.awaitValue { it == listOf(ScreenConfiguration.ClickTrackList) }
    }

    @Test
    fun `given opened file when going back then the screen is closed and nothing is stored`() = runTest {
        openedClickTracks.open(listOf(first))
        val viewModel = viewModel()

        viewModel.onBackClick()
        instanceKeeper.destroy()

        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.ClickTrackList), navigation.stack)
        assertEquals(emptyList(), openedClickTracks.items.value)
        assertEquals(emptyList(), repository.getAll().awaitValue { true })
    }

    @Test
    fun `given opened file when saving then its click tracks are stored`() = runTest {
        openedClickTracks.open(listOf(first, second))
        val viewModel = viewModel()

        viewModel.onSaveClick()

        val stored = repository.getAll().awaitValue { it.isNotEmpty() }
        assertEquals(listOf(first, second), stored.map { it.value })
    }

    @Test
    fun `given stored click track when opening a file with it then only it is marked as a duplicate`() = runTest {
        repository.insert(first)
        openedClickTracks.open(listOf(first, first.copy(name = "Renamed")))

        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { state -> state.items.any { it.isDuplicate } }
        assertEquals(listOf(true, false), state.items.map { it.isDuplicate })
        assertEquals(listOf(true, true), state.items.map { it.isSelected })
    }

    @Test
    fun `given several click tracks when toggling the selection then only the selected ones are counted`() = runTest {
        openedClickTracks.open(listOf(first, second))
        val viewModel = viewModel()

        viewModel.onItemToggleSelection(openedClickTracks.items.value.first().id)

        val state = viewModel.state.awaitValue { it.selectedCount == 1 }
        assertEquals(listOf(false, true), state.items.map { it.isSelected })
        assertEquals(listOf(second), openedClickTracks.selected)
    }

    @Test
    fun `given partly selected click tracks when toggling all then all are selected and then none`() = runTest {
        openedClickTracks.open(listOf(first, second))
        val viewModel = viewModel()
        viewModel.onItemToggleSelection(openedClickTracks.items.value.first().id)

        viewModel.onToggleSelectionOfAll()
        viewModel.state.awaitValue { it.selectedCount == 2 }
        viewModel.onToggleSelectionOfAll()

        viewModel.state.awaitValue { it.selectedCount == 0 }
        assertEquals(emptyList(), openedClickTracks.selected)
    }

    @Test
    fun `given deselected click track when opening another file then everything in it is selected`() = runTest {
        openedClickTracks.open(listOf(first, second))
        openedClickTracks.toggleSelection(openedClickTracks.items.value.first().id)

        openedClickTracks.open(listOf(second, first))

        assertEquals(listOf(second, first), openedClickTracks.selected)
    }

    @Test
    fun `given single click track when toggling its selection then it stays selected`() = runTest {
        openedClickTracks.open(listOf(first))
        val viewModel = viewModel()

        viewModel.onItemToggleSelection(openedClickTracks.items.value.single().id)
        viewModel.onToggleSelectionOfAll()

        assertEquals(listOf(first), openedClickTracks.selected)
    }
}
