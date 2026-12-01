package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextReplacement
import com.vsevolodganin.clicktrack.edit.EditClickTrackViewModel
import com.vsevolodganin.clicktrack.edit.toEditState
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultBeatsDuration
import com.vsevolodganin.clicktrack.model.DefaultMeasuresDuration
import com.vsevolodganin.clicktrack.model.DefaultTimeDuration
import com.vsevolodganin.clicktrack.testutil.ComposeTest
import com.vsevolodganin.clicktrack.training.TrainingEditState
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingViewModel
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class EditingScreensInteractionTest : ComposeTest() {
    private fun editViewModel() = mockk<EditClickTrackViewModel>(relaxed = true) {
        every { state } returns MutableStateFlow(PREVIEW_CLICK_TRACK_1.toEditState(showForwardButton = true))
    }

    private fun trainingViewModel(
        endingKind: TrainingEndingKind,
        segmentType: CueDuration.Type,
        errors: Set<TrainingEditState.Error> = emptySet(),
    ) = mockk<TrainingViewModel>(
        relaxed = true,
    ) {
        every { state } returns MutableStateFlow(
            TrainingEditState(
                startingTempo = 120,
                mode = TrainingEditState.TrainingMode.INCREASE_TEMPO,
                activeSegmentLengthType = segmentType,
                segmentLengthBeats = DefaultBeatsDuration,
                segmentLengthMeasures = DefaultMeasuresDuration,
                segmentLengthTime = DefaultTimeDuration,
                tempoChange = 5,
                activeEndingKind = endingKind,
                endingByTempo = TrainingEditState.Ending.ByTempo(160),
                endingByTime = TrainingEditState.Ending.ByTime(5.minutes),
                errors = errors,
            ),
        )
    }

    private fun replaceEachText(text: String) {
        val fields = composeRule.onAllNodes(hasSetTextAction())
        repeat(fields.fetchSemanticsNodes().size) { fields[it].performTextReplacement(text) }
    }

    @Test
    fun `given edited click track when clicking every control then navigation and cue actions are handled`() {
        val viewModel = editViewModel()
        composeRule.setContent { ClickTrackTheme { EditClickTrackScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onForwardClick()
            viewModel.onAddNewCueClick()
        }
    }

    @Test
    fun `given edited click track when typing into every field then edits are handled`() {
        val viewModel = editViewModel()
        composeRule.setContent { ClickTrackTheme { EditClickTrackScreenView(viewModel) } }

        replaceEachText("7")

        verify {
            viewModel.onNameChange("7")
            viewModel.onCueNameChange(0, "7")
        }
    }

    @Test
    fun `given training ending by tempo when clicking every control then actions are handled`() {
        val viewModel = trainingViewModel(TrainingEndingKind.BY_TEMPO, CueDuration.Type.MEASURES)
        composeRule.setContent { ClickTrackTheme { TrainingScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onAcceptClick()
        }
    }

    @Test
    fun `given training ending by time when typing into every field then edits are handled`() {
        val viewModel = trainingViewModel(TrainingEndingKind.BY_TIME, CueDuration.Type.TIME, setOf(TrainingEditState.Error.STARTING_TEMPO))
        composeRule.setContent { ClickTrackTheme { TrainingScreenView(viewModel) } }

        replaceEachText("3")
        clickEach()

        verify {
            viewModel.onStartingTempoChange(3)
            viewModel.onTempoChangeChange(3)
        }
    }

    @Test
    fun `given training with beats segment when typing into every field then segment length is handled`() {
        val viewModel = trainingViewModel(TrainingEndingKind.BY_TEMPO, CueDuration.Type.BEATS)
        composeRule.setContent { ClickTrackTheme { TrainingScreenView(viewModel) } }

        replaceEachText("3")

        verify { viewModel.onSegmentLengthChange(CueDuration.Beats(3)) }
    }
}
