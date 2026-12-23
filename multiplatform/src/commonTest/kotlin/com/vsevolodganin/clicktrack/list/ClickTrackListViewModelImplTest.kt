package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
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
    private val userPreferences = TestUserPreferences()

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = false)

    private fun viewModel(context: TestComponentContext = componentContext) = ClickTrackListViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        drawerNavigation = drawerNavigation,
        clickTrackRepository = repository,
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        stringResolver = TestStringResolver(),
        clickTrackRemover = ClickTrackRemover(repository),
        playerServiceAccess = playerServiceAccess,
        userPreferences = userPreferences.repository,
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
    fun `given list when adding click track then new looped click track is stored and opened for initial edit`() = runTest {
        val viewModel = viewModel()

        viewModel.onAddClick()

        val stack = navigation.stackFlow.awaitValue { it.size == 2 }
        val edit = assertIs<ScreenConfiguration.EditClickTrack>(stack.last())
        assertEquals(true, edit.isInitialEdit)
        val created = repository.getById(edit.id).first()!!.value
        assertEquals(true, created.loop)
        assertEquals(listOf(DefaultCue), created.cues)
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
        viewModel.removedName.awaitValue { it == "First" }

        viewModel.onUndoRemove()

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(first, second) }
        viewModel.removedName.awaitValue { it == null }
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
}
