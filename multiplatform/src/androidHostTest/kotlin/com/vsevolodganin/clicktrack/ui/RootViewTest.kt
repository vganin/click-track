package com.vsevolodganin.clicktrack.ui

import com.arkivanov.decompose.Child
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.MutableValue
import com.vsevolodganin.clicktrack.RootViewModel
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenViewModel
import com.vsevolodganin.clicktrack.about.AboutState
import com.vsevolodganin.clicktrack.drawer.DrawerState
import com.vsevolodganin.clicktrack.drawer.DrawerViewModel
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.settings.SettingsState
import com.vsevolodganin.clicktrack.testutil.ComposeTest
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.training.TrainingEditState
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class RootViewTest : ComposeTest() {
    private val drawerState = MutableStateFlow(DrawerState(isOpened = false, selectedItem = DrawerState.SelectedItem.METRONOME))
    private val drawer = mockk<DrawerViewModel>(relaxed = true) {
        every { state } returns drawerState
    }
    private val screens = listOf(
        ScreenConfiguration.ClickTrackList to ScreenViewModel.ClickTrackList(
            mockk(relaxed = true) { every { state } returns MutableStateFlow(ClickTrackListState(emptyList())) },
        ),
        ScreenConfiguration.PlayClickTrack(ClickTrackId.Database(1)) to ScreenViewModel.PlayClickTrack(
            mockk(relaxed = true) { every { state } returns MutableStateFlow(null) },
        ),
        ScreenConfiguration.EditClickTrack(ClickTrackId.Database(1), false) to ScreenViewModel.EditClickTrack(
            mockk(relaxed = true) { every { state } returns MutableStateFlow(null) },
        ),
        ScreenConfiguration.Metronome to ScreenViewModel.Metronome(
            mockk(relaxed = true) {
                every { state } returns MutableStateFlow(null)
            },
        ),
        ScreenConfiguration.Settings to ScreenViewModel.Settings(
            mockk(relaxed = true) {
                every { state } returns MutableStateFlow(
                    SettingsState(
                        theme = Theme.DARK,
                        ignoreAudioFocus = true,
                        language = AppLanguage.RUSSIAN,
                        showCrashSimulationButtons = false,
                    ),
                )
            },
        ),
        ScreenConfiguration.SoundLibrary to
            ScreenViewModel.SoundLibrary(mockk(relaxed = true) { every { state } returns MutableStateFlow(null) }),
        ScreenConfiguration.Training to ScreenViewModel.Training(
            mockk(relaxed = true) {
                every { state } returns MutableStateFlow(
                    TrainingEditState(
                        startingTempo = 120,
                        mode = TrainingEditState.TrainingMode.DECREASE_TEMPO,
                        activeSegmentLengthType = com.vsevolodganin.clicktrack.model.CueDuration.Type.BEATS,
                        segmentLengthBeats = com.vsevolodganin.clicktrack.model.DefaultBeatsDuration,
                        segmentLengthMeasures = com.vsevolodganin.clicktrack.model.DefaultMeasuresDuration,
                        segmentLengthTime = com.vsevolodganin.clicktrack.model.DefaultTimeDuration,
                        tempoChange = 5,
                        activeEndingKind = TrainingEndingKind.BY_TIME,
                        endingByTempo = TrainingEditState.Ending.ByTempo(160),
                        endingByTime = TrainingEditState.Ending.ByTime(5.minutes),
                        errors = emptySet(),
                    ),
                )
            },
        ),
        ScreenConfiguration.About to
            ScreenViewModel.About(mockk(relaxed = true) { every { state } returns MutableStateFlow(AboutState("1.0")) }),
        ScreenConfiguration.Polyrhythms to
            ScreenViewModel.Polyrhythms(mockk(relaxed = true) { every { state } returns MutableStateFlow(null) }),
    )
    private val stack = MutableValue(stackOf(1))
    private val root = object : RootViewModel {
        override val drawer = this@RootViewTest.drawer
        override val screens = stack
    }

    private fun stackOf(size: Int) = ChildStack(
        active = screens[size - 1].let { (config, viewModel) -> Child.Created(config, viewModel) },
        backStack = screens.take(size - 1).map { (config, viewModel) -> Child.Created(config, viewModel) },
    )

    @Test
    fun `given root view when every screen is pushed and popped then each screen is shown`() {
        composeRule.setContent { RootView(root) }

        (2..screens.size).forEach { size ->
            stack.value = stackOf(size)
            composeRule.waitForIdle()
        }
        stack.value = stackOf(1)

        composeRule.waitForIdle()
    }

    @Test
    fun `given closed drawer when drawer state opens then drawer actions are clickable`() {
        composeRule.setContent { RootView(root) }

        drawerState.value = drawerState.value.copy(isOpened = true)
        composeRule.waitForIdle()
        clickEach()

        verify {
            drawer.navigateToMetronome()
            drawer.navigateToTraining()
            drawer.navigateToPolyrhythms()
            drawer.navigateToSoundLibrary()
            drawer.navigateToSettings()
            drawer.navigateToAbout()
        }
    }
}
