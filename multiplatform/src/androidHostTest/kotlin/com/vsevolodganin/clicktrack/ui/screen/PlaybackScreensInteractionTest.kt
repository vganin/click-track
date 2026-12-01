package com.vsevolodganin.clicktrack.ui.screen

import com.vsevolodganin.clicktrack.metronome.MetronomeState
import com.vsevolodganin.clicktrack.metronome.MetronomeViewModel
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsState
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsViewModel
import com.vsevolodganin.clicktrack.testutil.ComposeTest
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PlaybackScreensInteractionTest : ComposeTest() {
    @Test
    fun `given stopped metronome with expanded options when clicking every control then actions are handled`() {
        val viewModel = mockk<MetronomeViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(
                MetronomeState(
                    90.bpm,
                    NotePattern.STRAIGHT_X1,
                    TimeSignature(4, 4),
                    isPlaying = false,
                    progress = null,
                    areOptionsExpanded = true,
                ),
            )
        }
        composeRule.setContent { ClickTrackTheme { MetronomeScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onToggleOptions()
            viewModel.onTogglePlay()
            viewModel.onBpmMeterClick()
        }
    }

    @Test
    fun `given playing metronome when clicking play then playback toggle is handled`() {
        val viewModel = mockk<MetronomeViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(
                MetronomeState(
                    90.bpm,
                    NotePattern.TRIPLET_X2,
                    TimeSignature(3, 4),
                    isPlaying = true,
                    progress = PlayProgress(500.milliseconds),
                    areOptionsExpanded = false,
                ),
            )
        }
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { ClickTrackTheme { MetronomeScreenView(viewModel) } }
        composeRule.mainClock.advanceTimeBy(1_000)

        clickEach()

        verify { viewModel.onTogglePlay() }
    }

    @Test
    fun `given playing click track when clicking every control then actions are handled`() {
        val viewModel = mockk<PlayClickTrackViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(
                PlayClickTrackState(PREVIEW_CLICK_TRACK_1, PlayProgress(4.seconds, isPaused = true), playTrackingMode = false),
            )
        }
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { ClickTrackTheme { PlayClickTrackScreenView(viewModel) } }
        composeRule.mainClock.advanceTimeBy(1_000)

        clickEach()
        composeRule.mainClock.advanceTimeBy(1_000)
        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onEditClick()
            viewModel.onTogglePlayStop()
            viewModel.onTogglePlayPause()
            viewModel.onTogglePlayTrackingMode()
        }
    }

    @Test
    fun `given playing polyrhythm when clicking every control then actions are handled`() {
        val viewModel = mockk<PolyrhythmsViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(
                PolyrhythmsState(TwoLayerPolyrhythm(120.bpm, 3, 2), isPlaying = true, playableProgress = PlayProgress(300.milliseconds)),
            )
        }
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { ClickTrackTheme { PolyrhythmsScreenView(viewModel) } }
        composeRule.mainClock.advanceTimeBy(1_000)

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onTogglePlay()
        }
    }
}
