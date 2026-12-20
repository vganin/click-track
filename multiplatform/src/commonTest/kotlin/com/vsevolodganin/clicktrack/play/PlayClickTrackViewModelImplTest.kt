package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.export.ExportWorkLauncher
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class PlayClickTrackViewModelImplTest : MainDispatcherTest() {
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

    private val componentContext = TestComponentContext()
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val clickTrack = ClickTrack(
        name = "Track",
        cues = listOf(
            Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(1)),
            Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(1)),
        ),
        loop = false,
    )
    private val id = repository.insert(clickTrack)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(id)))
    private val player = FakePlayerServiceAccess()
    private val exportWorkLauncher = RecordingExportWorkLauncher()

    private fun viewModel(context: TestComponentContext = componentContext) = PlayClickTrackViewModelImpl(
        componentContext = context.context,
        config = ScreenConfiguration.PlayClickTrack(id),
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        playerServiceAccess = player,
        exportWorkLauncher = exportWorkLauncher,
    )

    private suspend fun readyViewModel() = viewModel().also { it.state.awaitValue { state -> state != null } }

    private fun playing(isPaused: Boolean = false, position: Duration = 1.seconds) {
        player.playbackState.value = PlaybackState(id, PlayProgress(position, isPaused = isPaused))
    }

    @Test
    fun `given stored click track when creating view model then it is shown without progress`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(clickTrack, state.clickTrack.value)
        assertNull(state.playProgress)
    }

    @Test
    fun `given click track playing when creating view model then progress is shown`() = runTest {
        playing()

        val viewModel = viewModel()

        viewModel.state.awaitValue { it?.isPlaying == true }
    }

    @Test
    fun `given play screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given stopped click track when toggling play pause then it starts`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onTogglePlayPause()

        assertEquals(listOf<Call>(Call.Start(id, null, null)), player.calls)
    }

    @Test
    fun `given playing click track when toggling play pause then it pauses`() = runTest {
        playing()
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onTogglePlayPause()

        assertEquals(listOf<Call>(Call.Pause), player.calls)
    }

    @Test
    fun `given paused click track when toggling play pause then it resumes`() = runTest {
        playing(isPaused = true)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPaused == true } }

        viewModel.onTogglePlayPause()

        assertEquals(listOf<Call>(Call.Resume), player.calls)
    }

    @Test
    fun `given playing click track when stop is clicked then it stops`() = runTest {
        playing()
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onStopClick()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given first cue playing when next cue is clicked then playback starts from second cue`() = runTest {
        playing(isPaused = true)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onNextCueClick()

        assertEquals(listOf<Call>(Call.Start(id, 0.5, null)), player.calls)
    }

    @Test
    fun `given last cue playing when next cue is clicked then nothing is started`() = runTest {
        playing(isPaused = true, position = 5.seconds)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onNextCueClick()

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given start of second cue playing when previous cue is clicked then playback starts from first cue`() = runTest {
        playing(isPaused = true, position = 5.seconds)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onPreviousCueClick()

        assertEquals(listOf<Call>(Call.Start(id, 0.0, null)), player.calls)
    }

    @Test
    fun `given middle of second cue playing when previous cue is clicked then second cue restarts`() = runTest {
        playing(isPaused = true, position = 7.seconds)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onPreviousCueClick()

        assertEquals(listOf<Call>(Call.Start(id, 0.5, null)), player.calls)
    }

    @Test
    fun `given stopped click track when previous cue is clicked then nothing is started`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onPreviousCueClick()

        assertEquals(emptyList(), player.calls)
    }

    @Test
    fun `given click track when seeking then playback starts from that point`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onSeek(0.25)

        assertEquals(listOf<Call>(Call.Start(id, 0.25, null)), player.calls)
    }

    @Test
    fun `given click track when seeking past the end then progress is clamped`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onSeek(1.5)

        assertEquals(listOf<Call>(Call.Start(id, 1.0, null)), player.calls)
    }

    @Test
    fun `given click track without loop when toggling loop then it loops`() = runTest {
        val viewModel = readyViewModel()

        viewModel.onToggleLoop()

        viewModel.state.awaitValue { it?.clickTrack?.value?.loop == true }
    }

    @Test
    fun `given play screen when edit is clicked then click track is opened for editing`() {
        val viewModel = viewModel()

        viewModel.onEditClick()

        assertEquals(ScreenConfiguration.EditClickTrack(id, isInitialEdit = false), navigation.stack.last())
    }

    @Test
    fun `given play screen when remove is clicked then click track is removed and screen is popped`() = runTest {
        val viewModel = viewModel()

        viewModel.onRemoveClick()

        navigation.stackFlow.awaitValue { it == listOf(ScreenConfiguration.ClickTrackList) }
        assertNull(repository.getById(id).first())
    }

    @Test
    fun `given play screen when export is clicked then export is launched`() = runTest {
        val viewModel = viewModel()

        viewModel.onExportClick()

        exportWorkLauncher.launched.awaitValue { it == listOf(id) }
    }

    @Test
    fun `given export running when cancel is clicked then export is stopped`() = runTest {
        val viewModel = viewModel()

        viewModel.onCancelExportClick()

        exportWorkLauncher.stopped.awaitValue { it == listOf(id) }
    }

    @Test
    fun `given shown click track when recreating view model then state is restored immediately`() = runTest {
        readyViewModel()

        val recreated = viewModel(componentContext.recreate())

        assertEquals(clickTrack, recreated.state.value?.clickTrack?.value)
    }
}
