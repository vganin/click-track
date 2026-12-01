package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess.Call
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.awaitValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class MetronomeViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome))
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()

    private fun viewModel(context: TestComponentContext = componentContext) = MetronomeViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        playerServiceAccess = player,
        bpmMeter = BpmMeter(),
    )

    @Test
    fun `given stored preferences when creating view model then state reflects them`() = runTest {
        preferences.metronomeBpm.value = 90.bpm
        preferences.metronomePattern.value = NotePattern.TRIPLET_X2
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)

        val viewModel = viewModel()

        assertEquals(
            MetronomeState(
                bpm = 90.bpm,
                pattern = NotePattern.TRIPLET_X2,
                timeSignature = TimeSignature(3, 4),
                isPlaying = false,
                progress = null,
                areOptionsExpanded = false,
            ),
            viewModel.state.awaitValue { it != null },
        )
    }

    @Test
    fun `given metronome playback when creating view model then state is playing with progress`() = runTest {
        val progress = PlayProgress(1.seconds, isPaused = true)
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, progress)

        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it?.isPlaying == true }!!
        assertEquals(progress, state.progress)
    }

    @Test
    fun `given other playback when creating view model then state is not playing`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Database(1), PlayProgress(1.seconds))

        val viewModel = viewModel()

        assertEquals(null, viewModel.state.awaitValue { it != null }!!.progress)
    }

    @Test
    fun `given metronome screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given collapsed options when toggling options then they expand`() = runTest {
        val viewModel = viewModel()

        viewModel.onToggleOptions()

        viewModel.state.awaitValue { it?.areOptionsExpanded == true }
    }

    @Test
    fun `given expanded options when options are closed then they collapse`() = runTest {
        val viewModel = viewModel()
        viewModel.onOptionsExpandedChange(true)
        viewModel.state.awaitValue { it?.areOptionsExpanded == true }

        viewModel.onOptionsExpandedChange(false)

        viewModel.state.awaitValue { it?.areOptionsExpanded == false }
    }

    @Test
    fun `given expanded options when choosing pattern then pattern is stored and options collapse`() = runTest {
        val viewModel = viewModel()
        viewModel.onToggleOptions()
        viewModel.state.awaitValue { it?.areOptionsExpanded == true }

        viewModel.onPatternChoose(NotePattern.QUINTUPLET_X1)

        viewModel.state.awaitValue { it?.pattern == NotePattern.QUINTUPLET_X1 && !it.areOptionsExpanded }
        assertEquals(NotePattern.QUINTUPLET_X1, preferences.metronomePattern.value)
    }

    @Test
    fun `given view model when changing time signature then it is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onTimeSignatureChange(TimeSignature(7, 8))

        viewModel.state.awaitValue { it?.timeSignature == TimeSignature(7, 8) }
    }

    @Test
    fun `given view model when changing bpm by offset then offset is applied`() = runTest {
        val viewModel = viewModel()

        viewModel.onBpmChange(BeatsPerMinuteOffset(-20))

        viewModel.state.awaitValue { it?.bpm == 100.bpm }
    }

    @Test
    fun `given stopped metronome when toggling play then metronome starts`() = runTest {
        val viewModel = viewModel()
        viewModel.state.awaitValue { it != null }

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Start(ClickTrackId.Builtin.Metronome, null, null)), player.calls)
    }

    @Test
    fun `given playing metronome when toggling play then playback stops`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1.seconds))
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.isPlaying == true }

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given two taps made when tapping third time then measured bpm is stored`() = runTest {
        val viewModel = viewModel()
        repeat(2) { viewModel.onBpmMeterClick() }

        viewModel.onBpmMeterClick()

        viewModel.state.awaitValue { it?.bpm == BeatsPerMinute.MAX }
    }

    @Test
    fun `given single tap when tapping bpm meter then bpm is unchanged`() = runTest {
        val viewModel = viewModel()

        viewModel.onBpmMeterClick()

        assertEquals(120.bpm, preferences.metronomeBpm.value)
    }

    @Test
    fun `given expanded options saved when recreating view model then options stay expanded`() = runTest {
        val viewModel = viewModel()
        viewModel.onToggleOptions()
        viewModel.state.awaitValue { it?.areOptionsExpanded == true }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(true, recreated.state.value?.areOptionsExpanded)
    }
}
