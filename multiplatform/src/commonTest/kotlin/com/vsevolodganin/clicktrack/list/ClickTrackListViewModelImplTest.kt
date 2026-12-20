package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.export.ExportWorkLauncher
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingDrawerNavigation
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.StringResource

class ClickTrackListViewModelImplTest : MainDispatcherTest() {
    private class RecordingExportWorkLauncher : ExportWorkLauncher {
        val launched = MutableStateFlow(emptyList<ClickTrackId.Database>())
        val stopped = MutableStateFlow(emptyList<ClickTrackId.Database>())

        override suspend fun launchExportToAudioFile(clickTrackId: ClickTrackId.Database) {
            launched.value += clickTrackId
        }

        override fun stopExportToAudioFile(clickTrackId: ClickTrackId.Database) {
            stopped.value += clickTrackId
        }
    }

    private class TemplateStringResolver : StringResolver {
        override suspend fun resolve(resource: StringResource): String = when (resource.key) {
            "click_track_list_duplicate_name_template" -> "%1\$s (copy)"
            else -> resource.key
        }
    }

    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation()
    private val drawerNavigation = RecordingDrawerNavigation()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()
    private val exportWorkLauncher = RecordingExportWorkLauncher()

    private val first = ClickTrack("First", listOf(DefaultCue), loop = false)
    private val second = ClickTrack("Second", listOf(DefaultCue), loop = false)
    private val third = ClickTrack("Third", listOf(DefaultCue), loop = false)

    private fun viewModel(context: TestComponentContext = componentContext) = ClickTrackListViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        drawerNavigation = drawerNavigation,
        clickTrackRepository = repository,
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        stringResolver = TemplateStringResolver(),
        userPreferences = preferences,
        playerServiceAccess = player,
        exportWorkLauncher = exportWorkLauncher,
    )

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
    fun `given listed click track when editing it then it is opened for non initial edit`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()

        viewModel.onItemEdit(id)

        assertEquals(ScreenConfiguration.EditClickTrack(id, isInitialEdit = false), navigation.stack.last())
    }

    @Test
    fun `given listed click track when removing it then it disappears`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 }

        viewModel.onItemRemove(id)

        viewModel.state.awaitValue { it.items.isEmpty() }
        repository.getAll().awaitValue { it.isEmpty() }
    }

    @Test
    fun `given removed middle click track when undoing then it returns to its position`() = runTest {
        repository.insert(first)
        val secondId = repository.insert(second)
        repository.insert(third)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 3 }
        viewModel.onItemRemove(secondId)
        repository.getAll().awaitValue { it.size == 2 }

        viewModel.onItemRemoveUndo()

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(first, second, third) }
    }

    @Test
    fun `given playing click track when removing it then playback stops`() = runTest {
        val id = repository.insert(first)
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 1 && it.playback?.id == id }

        viewModel.onItemRemove(id)

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given listed click tracks when duplicating first then copy is stored right after it`() = runTest {
        val firstId = repository.insert(first)
        repository.insert(second)
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.items.size == 2 }

        viewModel.onItemDuplicate(firstId)

        val names = repository.getAll().awaitValue { it.size == 3 && it[1].value.name != second.name }.map { it.value.name }
        assertEquals(listOf("First", "First (copy)", "Second"), names)
    }

    @Test
    fun `given listed click track when exporting and cancelling then launcher receives both`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()
        viewModel.onItemExport(id)
        exportWorkLauncher.launched.awaitValue { it == listOf(id) }

        viewModel.onItemExportCancel(id)

        exportWorkLauncher.stopped.awaitValue { it == listOf(id) }
    }

    @Test
    fun `given idle click track when toggling play then it starts`() = runTest {
        val id = repository.insert(first)
        val viewModel = viewModel()

        viewModel.onItemTogglePlay(id)

        assertEquals(listOf<Call>(Call.Start(id, null, null)), player.calls)
    }

    @Test
    fun `given playing click track when toggling play then it pauses`() = runTest {
        val id = repository.insert(first)
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.playback?.id == id }

        viewModel.onItemTogglePlay(id)

        assertEquals(listOf<Call>(Call.Pause), player.calls)
    }

    @Test
    fun `given paused click track when toggling play then it resumes`() = runTest {
        val id = repository.insert(first)
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds, isPaused = true))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.playback?.id == id }

        viewModel.onItemTogglePlay(id)

        assertEquals(listOf<Call>(Call.Resume), player.calls)
    }

    @Test
    fun `given polyrhythm playing when reading state then no playback is shown`() = runTest {
        player.playbackState.value = PlaybackState(TwoLayerPolyrhythmId, PlayProgress(1.seconds))

        val viewModel = viewModel()

        assertEquals(null, viewModel.state.awaitValue { it.metronome != null }.playback)
    }

    @Test
    fun `given stored metronome settings when creating view model then expanded shortcut reflects them`() = runTest {
        preferences.metronomeBpm.value = 90.bpm
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)

        val viewModel = viewModel()

        assertEquals(
            MetronomeShortcutState(
                mode = MetronomeShortcutMode.EXPANDED,
                bpm = 90.bpm,
                timeSignature = TimeSignature(3, 4),
                accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.WEAK),
                progress = null,
            ),
            viewModel.state.awaitValue { it.metronome != null }.metronome,
        )
    }

    @Test
    fun `given expanded metronome when collapsing then collapsed mode is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onMetronomeExpandedChange(false)

        viewModel.state.awaitValue { it.metronome?.mode == MetronomeShortcutMode.COLLAPSED }
        assertEquals(MetronomeShortcutMode.COLLAPSED, preferences.metronomeShortcut.value)
    }

    @Test
    fun `given collapsed metronome when hiding and undoing then it is collapsed again`() = runTest {
        preferences.metronomeShortcut.value = MetronomeShortcutMode.COLLAPSED
        val viewModel = viewModel()
        viewModel.onMetronomeHide()
        viewModel.state.awaitValue { it.metronome?.mode == MetronomeShortcutMode.HIDDEN }

        viewModel.onMetronomeHideUndo()

        viewModel.state.awaitValue { it.metronome?.mode == MetronomeShortcutMode.COLLAPSED }
    }

    @Test
    fun `given hidden metronome when showing it then it is expanded`() = runTest {
        preferences.metronomeShortcut.value = MetronomeShortcutMode.HIDDEN
        val viewModel = viewModel()

        viewModel.onMetronomeShow()

        viewModel.state.awaitValue { it.metronome?.mode == MetronomeShortcutMode.EXPANDED }
    }

    @Test
    fun `given metronome shortcut when changing tempo then metronome tempo is stored`() = runTest {
        preferences.metronomeBpm.value = 120.bpm
        val viewModel = viewModel()

        viewModel.onMetronomeBpmChange(BeatsPerMinuteOffset(1))

        viewModel.state.awaitValue { it.metronome?.bpm == 121.bpm }
        assertEquals(121.bpm, preferences.metronomeBpm.value)
    }

    @Test
    fun `given stopped metronome when toggling play then metronome starts`() = runTest {
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.metronome != null }

        viewModel.onMetronomeTogglePlay()

        assertEquals(listOf<Call>(Call.Start(ClickTrackId.Builtin.Metronome, null, null)), player.calls)
    }

    @Test
    fun `given playing metronome when toggling play then playback stops`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.metronome?.isPlaying == true }

        viewModel.onMetronomeTogglePlay()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given metronome shortcut when clicking it then metronome screen opens`() {
        val viewModel = viewModel()

        viewModel.onMetronomeClick()

        assertEquals(ScreenConfiguration.Metronome, navigation.stack.last())
    }

    @Test
    fun `given playing click track when clicking now playing bar then it is opened for playing`() = runTest {
        val id = repository.insert(first)
        player.playbackState.value = PlaybackState(id, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.playback?.id == id }

        viewModel.onNowPlayingClick()

        assertEquals(ScreenConfiguration.PlayClickTrack(id), navigation.stack.last())
    }

    @Test
    fun `given playing metronome when pausing from now playing bar then playback pauses`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it.playback != null }

        viewModel.onNowPlayingTogglePause()

        assertEquals(listOf<Call>(Call.Pause), player.calls)
    }

    @Test
    fun `given now playing bar when stopping then playback stops`() {
        val viewModel = viewModel()

        viewModel.onNowPlayingStop()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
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

        viewModel.state.awaitValue { state -> state.items.map { it.value } == listOf(second, first) }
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
