package com.vsevolodganin.clicktrack.calibration

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.interval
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
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.test.runTest

class AudioOffsetCalibrationViewModelImplTest : MainDispatcherTest() {
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.Settings, ScreenConfiguration.AudioOffsetCalibration))
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()

    private val viewModel = AudioOffsetCalibrationViewModelImpl(
        componentContext = TestComponentContext().context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        playerServiceAccess = player,
    )

    @Test
    fun `given nothing playing when tapping then calibration playback starts`() {
        val calibration = viewModel

        calibration.onTap()

        assertEquals(listOf<Call>(Call.Start(ClickTrackId.Builtin.Calibration, null, null)), player.calls)
    }

    @Test
    fun `given calibration playing when tapping required times late then offset is measured and playback stops`() = runTest {
        playCalibrationAt(CALIBRATION_BPM.interval * 3 + 40.milliseconds)

        repeat(CALIBRATION_TAP_COUNT) { viewModel.onTap() }

        val state = viewModel.state.awaitValue { it.isComplete }
        assertEquals(40.milliseconds, state.measuredOffset)
        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given saved offset when measuring then measured offset builds on it`() = runTest {
        preferences.visualOffset.value = 100.milliseconds
        playCalibrationAt(CALIBRATION_BPM.interval * 2 - 20.milliseconds)

        repeat(CALIBRATION_TAP_COUNT) { viewModel.onTap() }

        assertEquals(80.milliseconds, viewModel.state.awaitValue { it.isComplete }.measuredOffset)
    }

    @Test
    fun `given measured offset when saving then it is stored and screen is popped`() = runTest {
        playCalibrationAt(CALIBRATION_BPM.interval + 25.milliseconds)
        repeat(CALIBRATION_TAP_COUNT) { viewModel.onTap() }
        viewModel.state.awaitValue { it.isComplete }

        viewModel.onSaveClick()

        assertEquals(25.milliseconds, preferences.visualOffset.value)
        assertEquals(listOf<ScreenConfiguration>(ScreenConfiguration.Settings), navigation.stack)
    }

    @Test
    fun `given taps when starting over then tap count resets`() = runTest {
        playCalibrationAt(CALIBRATION_BPM.interval)
        viewModel.onTap()
        viewModel.state.awaitValue { it.tapCount == 1 }

        viewModel.onStartOverClick()

        viewModel.state.awaitValue { it.tapCount == 0 }
    }

    @Test
    fun `given saved offset when resetting then offset is zero`() = runTest {
        preferences.visualOffset.value = 60.milliseconds

        viewModel.onResetClick()

        viewModel.state.awaitValue { it.savedOffset == Duration.ZERO }
        assertEquals(Duration.ZERO, preferences.visualOffset.value)
    }

    private suspend fun playCalibrationAt(position: Duration) {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Calibration, PlayProgress(position, isPaused = true))
        viewModel.state.awaitValue { it.isPlaying }
    }
}
