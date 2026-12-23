package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.BeatAccent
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
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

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
                accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.WEAK),
                canReset = true,
                isAccentHintVisible = true,
                isWheelHintNeeded = true,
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
    fun `given old signature still sounding when signature changes then beats keep their place in the bar`() = runTest {
        preferences.metronomeBpm.value = 120.bpm
        player.playbackState.value =
            PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1.seconds, isPaused = true), duration = 2.seconds)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onTimeSignatureChange(TimeSignature(8, 4))

        val state = viewModel.state.awaitValue { it?.timeSignature == TimeSignature(8, 4) }!!
        assertEquals(2.seconds, state.progress?.realPosition)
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
    fun `given view model when setting tempo then it is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onBpmSet(77.bpm)

        viewModel.state.awaitValue { it?.bpm == 77.bpm }
        assertEquals(77.bpm, preferences.metronomeBpm.value)
    }

    @Test
    fun `given default accents when toggling beat then its accent advances and is stored`() = runTest {
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)
        val viewModel = viewModel()

        viewModel.onBeatAccentToggle(1)

        viewModel.state.awaitValue { it?.accents == listOf(BeatAccent.STRONG, BeatAccent.MUTED, BeatAccent.WEAK) }
        assertEquals(listOf(BeatAccent.STRONG, BeatAccent.MUTED, BeatAccent.WEAK), preferences.metronomeBeatAccents.value)
    }

    @Test
    fun `given beat out of time signature when toggling then accents are unchanged`() = runTest {
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)
        val viewModel = viewModel()

        viewModel.onBeatAccentToggle(5)

        assertEquals(emptyList(), preferences.metronomeBeatAccents.value)
    }

    @Test
    fun `given stored accents for more beats when state is built then accents fit time signature`() = runTest {
        preferences.metronomeBeatAccents.value = listOf(BeatAccent.MUTED, BeatAccent.WEAK, BeatAccent.STRONG, BeatAccent.STRONG)
        preferences.metronomeTimeSignature.value = TimeSignature(2, 4)

        val viewModel = viewModel()

        assertEquals(listOf(BeatAccent.MUTED, BeatAccent.WEAK), viewModel.state.awaitValue { it != null }!!.accents)
    }

    @Test
    fun `given changed settings when resetting then defaults are restored`() = runTest {
        preferences.metronomeBpm.value = 90.bpm
        preferences.metronomePattern.value = NotePattern.TRIPLET_X2
        preferences.metronomeTimeSignature.value = TimeSignature(7, 8)
        preferences.metronomeBeatAccents.value = listOf(BeatAccent.MUTED)
        val viewModel = viewModel()

        viewModel.onReset()

        val state = viewModel.state.awaitValue { it?.canReset == false }!!
        assertEquals(120.bpm, state.bpm)
        assertEquals(NotePattern.STRAIGHT_X1, state.pattern)
        assertEquals(TimeSignature(4, 4), state.timeSignature)
        assertEquals(listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.WEAK, BeatAccent.WEAK), state.accents)
    }

    @Test
    fun `given default settings when creating view model then reset is unavailable`() = runTest {
        val viewModel = viewModel()

        val state = viewModel.state.awaitValue { it != null }!!

        assertEquals(false, state.canReset)
    }

    @Test
    fun `given stored accents equal to defaults when creating view model then reset is unavailable`() = runTest {
        preferences.metronomeBeatAccents.value = listOf(BeatAccent.STRONG, BeatAccent.WEAK)

        val viewModel = viewModel()

        assertEquals(false, viewModel.state.awaitValue { it != null }!!.canReset)
    }

    @Test
    fun `given default settings when tempo changes then reset becomes available`() = runTest {
        val viewModel = viewModel()

        viewModel.onBpmChange(BeatsPerMinuteOffset(1))

        viewModel.state.awaitValue { it?.canReset == true }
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

    @Test
    fun `given visible accent hint when toggling beat then hint is dismissed for good`() = runTest {
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.isAccentHintVisible == true }

        viewModel.onBeatAccentToggle(1)

        viewModel.state.awaitValue { it?.isAccentHintVisible == false }
        assertEquals(true, preferences.isMetronomeAccentHintDismissed.value)
    }

    @Test
    fun `given needed wheel hint when it is shown then it is not needed again`() = runTest {
        val viewModel = viewModel()
        viewModel.state.awaitValue { it?.isWheelHintNeeded == true }

        viewModel.onWheelHintShow()

        viewModel.state.awaitValue { it?.isWheelHintNeeded == false }
        assertEquals(true, preferences.isMetronomeWheelHintShown.value)
    }

    @Test
    fun `given hints already seen when resetting then they stay hidden`() = runTest {
        preferences.isMetronomeAccentHintDismissed.value = true
        preferences.isMetronomeWheelHintShown.value = true
        preferences.metronomeBpm.value = 90.bpm
        val viewModel = viewModel()

        viewModel.onReset()

        val state = viewModel.state.awaitValue { it?.canReset == false }!!
        assertEquals(false, state.isAccentHintVisible)
        assertEquals(false, state.isWheelHintNeeded)
    }
}
