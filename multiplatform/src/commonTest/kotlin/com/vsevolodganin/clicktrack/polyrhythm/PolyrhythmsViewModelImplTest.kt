package com.vsevolodganin.clicktrack.polyrhythm

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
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
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class PolyrhythmsViewModelImplTest : MainDispatcherTest() {
    private val componentContext = TestComponentContext()
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Polyrhythms))
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()

    private fun viewModel(context: TestComponentContext = componentContext) = PolyrhythmsViewModelImpl(
        componentContext = context.context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        playerServiceAccess = player,
    )

    @Test
    fun `given stored polyrhythm when creating view model then it is shown as stopped`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(90.bpm, 5, 4)

        val viewModel = viewModel()

        assertEquals(
            PolyrhythmsState(TwoLayerPolyrhythm(90.bpm, 5, 4), isPlaying = false, playableProgress = null, canReset = true),
            viewModel.state.awaitValue { it != null },
        )
    }

    @Test
    fun `given polyrhythm playing when creating view model then progress is shown`() = runTest {
        val progress = PlayProgress(1.seconds, isPaused = true)
        player.playbackState.value = PlaybackState(TwoLayerPolyrhythmId, progress)

        val viewModel = viewModel()

        assertEquals(progress, viewModel.state.awaitValue { it?.isPlaying == true }!!.playableProgress)
    }

    @Test
    fun `given old tempo still sounding when tempo changes then the hand keeps its place in the cycle`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(120.bpm, 3, 2)
        player.playbackState.value =
            PlaybackState(TwoLayerPolyrhythmId, PlayProgress(750.milliseconds, isPaused = true), duration = 1.5.seconds)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onBpmChange(60.bpm)

        val state = viewModel.state.awaitValue { it?.twoLayerPolyrhythm?.bpm == 60.bpm }!!
        assertEquals(1.5.seconds, state.playableProgress?.realPosition)
    }

    @Test
    fun `given polyrhythm screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given stopped polyrhythm when toggling play then it starts`() = runTest {
        val viewModel = viewModel().also { it.state.awaitValue { state -> state != null } }

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Start(TwoLayerPolyrhythmId, null, null)), player.calls)
    }

    @Test
    fun `given playing polyrhythm when toggling play then it stops`() = runTest {
        player.playbackState.value = PlaybackState(TwoLayerPolyrhythmId, PlayProgress(1.seconds))
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.isPlaying == true } }

        viewModel.onTogglePlay()

        assertEquals(listOf<Call>(Call.Stop), player.calls)
    }

    @Test
    fun `given polyrhythm when changing tempo then it is stored and layers stay`() = runTest {
        val viewModel = viewModel()

        viewModel.onBpmChange(95.bpm)

        viewModel.state.awaitValue { it?.twoLayerPolyrhythm == TwoLayerPolyrhythm(95.bpm, 3, 2) }
    }

    @Test
    fun `given polyrhythm when changing first layer then value is coerced into valid range`() = runTest {
        val viewModel = viewModel()

        viewModel.onLayer1Change(100)

        viewModel.state.awaitValue { it?.twoLayerPolyrhythm?.layer1 == 32 }
    }

    @Test
    fun `given polyrhythm when changing second layer then value is coerced into valid range`() = runTest {
        val viewModel = viewModel()

        viewModel.onLayer2Change(0)

        viewModel.state.awaitValue { it?.twoLayerPolyrhythm?.layer2 == 1 }
    }

    @Test
    fun `given shown polyrhythm when recreating view model then state is restored immediately`() = runTest {
        viewModel().state.awaitValue { it != null }

        val recreated = viewModel(componentContext.recreate())

        assertEquals(TwoLayerPolyrhythm(120.bpm, 3, 2), recreated.state.value?.twoLayerPolyrhythm)
    }

    @Test
    fun `given changed polyrhythm when resetting then tempo and layers return to defaults`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(90.bpm, 5, 4)
        val viewModel = viewModel().also { it.state.awaitValue { state -> state?.canReset == true } }

        viewModel.onReset()

        val state = viewModel.state.awaitValue { it?.canReset == false }!!
        assertEquals(TwoLayerPolyrhythm(120.bpm, 3, 2), state.twoLayerPolyrhythm)
    }
}
