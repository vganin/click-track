package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.share.ClickTrackFileFormat
import com.vsevolodganin.clicktrack.share.ClickTrackSharing
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.FakeSharedFiles
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingDrawerNavigation
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickTrackListViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation()
    private val drawerNavigation = RecordingDrawerNavigation()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)

    private val playerServiceAccess = FakePlayerServiceAccess()
    private val sharedFiles = FakeSharedFiles()
    private val userPreferences = TestUserPreferences()

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = false)

    private fun viewModel(context: TestComponentContext = componentContext) = ClickTrackListViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        drawerNavigation = drawerNavigation,
        clickTrackRepository = repository,
        clickTrackRemover = ClickTrackRemover(repository),
        playerServiceAccess = playerServiceAccess,
        userPreferences = userPreferences.repository,
        sharing = ClickTrackSharing(repository, ClickTrackFileFormat(), sharedFiles, TestStringResolver()),
        sharedFiles = sharedFiles,
    )

    private fun playbackState(id: PlayableId, isPaused: Boolean = false) = PlaybackState(id, PlayProgress(1.seconds, isPaused))

    @Test
    fun `given stored click tracks when creating view model then they are listed`() = runTest {
        repository.insert(first)
        repository.insert(second)

        val viewModel = viewModel()

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(first, second) }
    }

    @Test
    fun `given list when adding click track then editing opens and nothing is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddClick()

        assertEquals(ScreenConfiguration.EditClickTrack(id = null), navigation.stack.last())
        assertEquals(emptyList(), repository.getAllNames())
    }

    @Test
    fun `given listed click track when clicking it then it is opened for playing`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()

        viewModel.onItemClick(id)

        assertEquals(ScreenConfiguration.PlayClickTrack(id), navigation.stack.last())
    }

    @Test
    fun `given listed click track when removing it then it disappears`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }

        viewModel.onItemRemove(id)

        viewModel.state.awaitValue { it.items.isEmpty() }
    }

    @Test
    fun `given removed click track when undoing then it returns to its place`() = runTest {
        val id = repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.onItemRemove(id)
        viewModel.message.awaitValue { it == ClickTrackListMessage.Removed(listOf("First")) }

        viewModel.onMessageUndo()

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(first, second) }
        viewModel.message.awaitValue { it == null }
    }

    @Test
    fun `given playing click track when removing it then playback stops`() = runTest {
        val id = repository.insert(first)
        playerServiceAccess.playbackState.value = playbackState(id)
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it is DockState.ClickTrack }

        viewModel.onItemRemove(id)

        assertEquals(listOf<Call>(Call.Stop), playerServiceAccess.calls)
    }

    @Test
    fun `given nothing playing when toggling click track then it starts`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()

        viewModel.onItemTogglePlay(id)

        assertEquals(listOf<Call>(Call.Start(id, null, null)), playerServiceAccess.calls)
    }

    @Test
    fun `given playing click track when toggling it then it pauses`() = runTest {
        val id = repository.insert(first)
        playerServiceAccess.playbackState.value = playbackState(id)
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it is DockState.ClickTrack }

        viewModel.onItemTogglePlay(id)

        assertEquals(listOf<Call>(Call.Pause), playerServiceAccess.calls)
    }

    @Test
    fun `given paused click track when toggling it in the dock then it resumes`() = runTest {
        val id = repository.insert(first)
        playerServiceAccess.playbackState.value = playbackState(id, isPaused = true)
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it is DockState.ClickTrack }

        viewModel.onDockTogglePlay()

        assertEquals(listOf<Call>(Call.Resume), playerServiceAccess.calls)
    }

    @Test
    fun `given nothing playing when toggling the dock then metronome starts`() = runTest {
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it is DockState.Metronome }

        viewModel.onDockTogglePlay()

        assertEquals(listOf<Call>(Call.Start(ClickTrackId.Builtin.Metronome, null, null)), playerServiceAccess.calls)
    }

    @Test
    fun `given playing metronome when toggling the dock then it stops`() = runTest {
        playerServiceAccess.playbackState.value = playbackState(ClickTrackId.Builtin.Metronome)
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it?.progress != null }

        viewModel.onDockTogglePlay()

        assertEquals(listOf<Call>(Call.Stop), playerServiceAccess.calls)
    }

    @Test
    fun `given playing polyrhythm when clicking the dock then polyrhythms open`() = runTest {
        playerServiceAccess.playbackState.value = playbackState(TwoLayerPolyrhythmId)
        val viewModel = viewModel()
        viewModel.dock.awaitValue { it is DockState.Polyrhythm }

        viewModel.onDockClick()

        assertEquals(ScreenConfiguration.Polyrhythms, navigation.stack.last())
    }

    @Test
    fun `given sound test playing when showing the dock then it is an idle metronome`() = runTest {
        playerServiceAccess.playbackState.value = playbackState(
            ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Builtin(BuiltinClickSounds.BEEP)),
        )

        val viewModel = viewModel()

        val dock = assertIs<DockState.Metronome>(viewModel.dock.awaitValue { it != null })
        assertEquals(null, dock.progress)
    }

    @Test
    fun `given list when choosing training then training opens`() = runTest {
        val viewModel = viewModel()

        viewModel.onTrainingClick()

        assertEquals(ScreenConfiguration.Training, navigation.stack.last())
    }

    @Test
    fun `given list when clicking menu then drawer opens`() {
        val viewModel = viewModel()

        viewModel.onMenuClick()

        assertEquals(true, drawerNavigation.isOpened)
    }

    @Test
    fun `given two click tracks when moving first to the end then order changes in state`() = runTest {
        repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }

        viewModel.onItemMove(0, 1)

        assertEquals(listOf(second, first), viewModel.state.value.items.map { it.value })
    }

    @Test
    fun `given moved click tracks when move is finished then ordering is stored`() = runTest {
        repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }
        viewModel.onItemMove(0, 1)

        viewModel.onItemMoveFinished()

        assertEquals(listOf(second, first), repository.getAll().first().map { it.value })
    }

    @Test
    fun `given listed click tracks when recreating view model then they are restored before loading`() = runTest {
        repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(listOf(first), recreated.state.value.items.map { it.value })
    }

    @Test
    fun `given selected click tracks when removing them then they disappear and selection ends`() = runTest {
        val ids = listOf(first, second, first.copy(name = "Third")).map(repository::insert)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 3 }
        viewModel.onItemSelectionToggle(ids[0])
        viewModel.onItemSelectionToggle(ids[2])

        viewModel.onSelectionRemove()

        viewModel.state.awaitValue { state -> state.items.map { it.id } == listOf(ids[1]) }
        viewModel.message.awaitValue { it == ClickTrackListMessage.Removed(listOf("First", "Third")) }
        assertEquals(emptySet(), viewModel.selectedIds.value)
    }

    @Test
    fun `given several removed click tracks when undoing then all of them return to their places`() = runTest {
        val ids = listOf(first, second, first.copy(name = "Third")).map(repository::insert)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 3 }
        viewModel.onSelectionToggleAll()
        viewModel.onSelectionRemove()
        viewModel.message.awaitValue { it == ClickTrackListMessage.Removed(listOf("First", "Second", "Third")) }

        viewModel.onMessageUndo()

        viewModel.state.awaitValue { state -> state.items.map { it.id } == ids }
    }

    @Test
    fun `given playing click track among selected when removing them then playback stops`() = runTest {
        val ids = listOf(first, second).map(repository::insert)
        playerServiceAccess.playbackState.value = playbackState(ids[1])
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }
        viewModel.dock.awaitValue { it is DockState.ClickTrack }
        viewModel.onSelectionToggleAll()

        viewModel.onSelectionRemove()

        assertEquals(listOf<Call>(Call.Stop), playerServiceAccess.calls)
    }

    @Test
    fun `given selected click track when it is removed elsewhere then selection ends`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }
        viewModel.onItemSelectionToggle(id)

        repository.remove(listOf(id))

        viewModel.selectedIds.awaitValue { it.isEmpty() }
    }

    private suspend fun stackedViewModel(): Pair<ClickTrackListViewModelImpl, List<ClickTrackId.Database>> {
        val ids = List(5) { repository.insert(first.copy(name = "$it")) }
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 5 }
        viewModel.onItemSelectionToggle(ids[0])
        viewModel.onItemSelectionToggle(ids[3])
        return viewModel to ids
    }

    @Test
    fun `given selected click tracks when dragging one of them then all land together in their order`() = runTest {
        val (viewModel, ids) = stackedViewModel()

        viewModel.onItemMoveStarted(ids[3])
        viewModel.onItemMove(2, 1)
        viewModel.onItemMoveFinished()

        val expected = listOf(ids[1], ids[0], ids[3], ids[2], ids[4])
        assertEquals(expected, repository.getAll().first().map { it.id })
        assertEquals(setOf(ids[0], ids[3]), viewModel.selectedIds.value)
        viewModel.message.awaitValue { it == ClickTrackListMessage.Moved(2) }
    }

    @Test
    fun `given moved selection when undoing then previous order returns`() = runTest {
        val (viewModel, ids) = stackedViewModel()
        viewModel.onItemMoveStarted(ids[3])
        viewModel.onItemMove(2, 1)
        viewModel.onItemMoveFinished()

        viewModel.onMessageUndo()

        assertEquals(ids, repository.getAll().first().map { it.id })
        viewModel.message.awaitValue { it == null }
    }

    @Test
    fun `given selected click tracks when sharing them then they are in one file and selection ends`() = runTest {
        repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }
        viewModel.onSelectionToggleAll()

        viewModel.onSelectionShare()

        val file = sharedFiles.shared.awaitValue { it != null }!!
        assertEquals(ClickTrackFileFormat().encode(listOf(first, second)), file.text)
        assertEquals(emptySet(), viewModel.selectedIds.value)
    }

    @Test
    fun `given list when adding from a file then a file can be chosen`() {
        val viewModel = viewModel()

        viewModel.onAddFromFileClick()

        assertEquals(1, sharedFiles.chooseCount)
    }
}
