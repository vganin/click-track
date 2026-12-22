package com.vsevolodganin.clicktrack.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.training.TrainingClickTrackGenerator
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import com.vsevolodganin.clicktrack.training.TrainingState
import com.vsevolodganin.clicktrack.training.TrainingViewModel
import com.vsevolodganin.clicktrack.training.toValidState
import com.vsevolodganin.clicktrack.ui.screen.TrainingScreenView
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en-w411dp-h800dp-xhdpi")
class TrainingScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val viewModel = FakeTrainingViewModel()

    @Test
    fun `given ending after time when holding plus then time keeps growing second by second`() {
        setContent()
        val longer = composeRule.onAllNodesWithContentDescription("Longer").onLast().performScrollTo()

        longer.performTouchInput {
            down(center)
            advanceEventTime(1_000)
            up()
        }

        assertTrue(viewModel.endingTimes.size > 3)
        assertEquals(List(viewModel.endingTimes.size) { 4.minutes + (it + 1).seconds }, viewModel.endingTimes)
    }

    @Test
    fun `given ending after time when choosing to slow down then direction changes`() {
        setContent()

        composeRule.onNodeWithText("Slow down").performScrollTo().performClick()

        composeRule.onNodeWithText("Slow down by").assertExists()
    }

    @Test
    fun `given ending after time when switching to ending at tempo then direction choice disappears`() {
        setContent()

        composeRule.onNodeWithText("At a tempo").performScrollTo().performClick()

        composeRule.onNodeWithText("Slow down").assertDoesNotExist()
    }

    private fun setContent() = composeRule.setContent {
        ClickTrackTheme {
            TrainingScreenView(viewModel)
        }
    }
}

private class FakeTrainingViewModel : TrainingViewModel {
    val endingTimes = mutableListOf<Duration>()

    override val state = MutableStateFlow(
        stateOf(
            TrainingSettings(
                startingTempo = 120.bpm,
                mode = TrainingMode.INCREASE_TEMPO,
                tempoChange = 5.bpm,
                segmentLength = CueDuration.Measures(4),
                endingKind = TrainingEndingKind.BY_TIME,
                endingTime = 4.minutes,
            ),
        ),
    )

    override fun onBackClick() = Unit

    override fun onCreateClick() = Unit

    override fun onReset() = Unit

    override fun onStartingTempoChange(tempo: BeatsPerMinute) = update { withStartingTempo(tempo) }

    override fun onTempoChangeSet(tempoChange: BeatsPerMinute) = update { copy(tempoChange = tempoChange) }

    override fun onModeChange(mode: TrainingMode) = update { withMode(mode) }

    override fun onSegmentLengthChange(segmentLength: CueDuration) = update { copy(segmentLength = segmentLength) }

    override fun onSegmentLengthTypeChange(type: CueDuration.Type) = update { withSegmentLengthType(type) }

    override fun onEndingKindChange(kind: TrainingEndingKind) = update { withEndingKind(kind) }

    override fun onEndingTempoChange(tempo: BeatsPerMinute) = update { withEndingTempo(tempo) }

    override fun onEndingTimeChange(time: Duration) {
        endingTimes += time
        update { copy(endingTime = time) }
    }

    private fun update(change: TrainingSettings.() -> TrainingSettings) {
        state.value = stateOf(state.value.settings.change())
    }

    private fun stateOf(settings: TrainingSettings) = TrainingState(
        settings = settings,
        clickTrack = TrainingClickTrackGenerator().generate(settings.toValidState(), name = ""),
        canReset = false,
    )
}
