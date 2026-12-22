package com.vsevolodganin.clicktrack.training

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_training_click_track_template
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class TrainingViewModelImplTest : MainDispatcherTest() {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Training))
    private val preferences = TestUserPreferences().repository

    private fun viewModel() = TrainingViewModelImpl(
        componentContext = TestComponentContext().context,
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        userPreferences = preferences,
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        trainingClickTrackGenerator = TrainingClickTrackGenerator(),
        stringResolver = TestStringResolver(),
    )

    @Test
    fun `given default stored training when creating view model then its click track is shown`() {
        val state = viewModel().state.value

        assertEquals(preferences.trainingState.value.toSettings(), state.settings)
        assertEquals(listOf(120, 125, 130, 135, 140, 145, 150, 155, 160), state.clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given training screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given training when changing all settings then they are persisted and shown`() = runTest {
        val viewModel = viewModel()

        viewModel.onStartingTempoChange(90.bpm)
        viewModel.onTempoChangeSet(12.bpm)
        viewModel.onSegmentLengthChange(CueDuration.Measures(6))
        viewModel.onEndingTempoChange(100.bpm)

        val stored = preferences.trainingState.flow.awaitValue { it.toSettings() == viewModel.state.value.settings }
        assertEquals(90.bpm, stored.startingTempo)
        assertEquals(12.bpm, stored.tempoChange)
        assertEquals(CueDuration.Measures(6), stored.segmentLength)
        assertEquals(listOf(90, 100), viewModel.state.value.clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given training ending after time when changing time then click track lasts exactly that long`() {
        val viewModel = viewModel()
        viewModel.onEndingKindChange(TrainingEndingKind.BY_TIME)

        viewModel.onEndingTimeChange(70.seconds)

        assertEquals(70.seconds, viewModel.state.value.clickTrack.durationInTime)
    }

    @Test
    fun `given training when creating click track then generated click track replaces training screen`() = runTest {
        val viewModel = viewModel()

        viewModel.onCreateClick()

        val stack = navigation.stackFlow.awaitValue { it.last() is ScreenConfiguration.PlayClickTrack }
        val play = assertIs<ScreenConfiguration.PlayClickTrack>(stack.last())
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, play), stack)
        val created = repository.getById(play.id).first()!!.value
        assertEquals("${Res.string.general_unnamed_training_click_track_template.key} 1", created.name)
        assertEquals(listOf(120, 125, 130, 135, 140, 145, 150, 155, 160), created.cues.map { it.bpm.value })
    }

    @Test
    fun `given default training when nothing is changed then there is nothing to reset`() {
        val viewModel = viewModel()

        val state = viewModel.state.value

        assertFalse(state.canReset)
    }

    @Test
    fun `given changed training when resetting then defaults are shown and stored`() = runTest {
        val viewModel = viewModel()
        val defaults = viewModel.state.value
        viewModel.onStartingTempoChange(90.bpm)
        viewModel.onEndingKindChange(TrainingEndingKind.BY_TIME)
        viewModel.onEndingTimeChange(70.seconds)
        assertTrue(viewModel.state.value.canReset)

        viewModel.onReset()

        assertEquals(defaults, viewModel.state.value)
        preferences.trainingState.flow.awaitValue { it.toSettings() == defaults.settings }
    }
}
