package com.vsevolodganin.clicktrack.training

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_training_click_track_template
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.common.BpmValidator
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class TrainingViewModelImplTest : MainDispatcherTest() {
    private val repository = ClickTrackRepository(createTestDatabase(), Json)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Training))
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()

    private fun viewModel() = TrainingViewModelImpl(
        componentContext = TestComponentContext().context,
        navigation = navigation.navigation,
        clickTrackRepository = repository,
        userPreferences = preferences,
        stateValidator = TrainingStateValidator(BpmValidator()),
        newClickTrackNameSuggester = NewClickTrackNameSuggester(repository),
        trainingClickTrackGenerator = TrainingClickTrackGenerator(),
        stringResolver = TestStringResolver(),
        playerServiceAccess = player,
    )

    @Test
    fun `given default stored training when creating view model then edit state mirrors it`() {
        val stored = preferences.trainingState.value

        val state = viewModel().state.value

        assertEquals(stored.startingTempo.value, state.startingTempo)
        assertEquals(stored.mode, state.mode)
        assertEquals(stored.segmentLength, state.segmentLength)
        assertEquals(stored.tempoChange.value, state.tempoChange)
        assertEquals(TrainingEndingKind.BY_TEMPO, state.activeEndingKind)
        assertEquals(DefaultEndingByTime.duration, state.endingByTime.duration)
    }

    @Test
    fun `given stored training ending by time when creating view model then time ending is active`() {
        preferences.trainingState.value = preferences.trainingState.value.copy(
            segmentLength = CueDuration.Time(30.seconds),
            ending = TrainingValidState.Ending.ByTime(2.minutes),
        )

        val state = viewModel().state.value

        assertEquals(TrainingEndingKind.BY_TIME, state.activeEndingKind)
        assertEquals(2.minutes, state.endingByTime.duration)
        assertEquals(DefaultEndingByTempo.endingTempo, state.endingByTempo.endingTempo)
        assertEquals(CueDuration.Time(30.seconds), state.segmentLength)
    }

    @Test
    fun `given default stored training when creating view model then preview lists generated steps`() {
        val viewModel = viewModel()

        val preview = assertNotNull(viewModel.state.value.preview)

        assertEquals(listOf(120, 125, 130, 135, 140, 145, 150, 155, 160), preview.steps.map { it.bpm })
        assertEquals(8.seconds, preview.steps.first().duration)
        assertEquals(preview.steps.fold(Duration.ZERO) { acc, step -> acc + step.duration }, preview.totalDuration)
    }

    @Test
    fun `given training when changing tempo change then preview is regenerated`() = runTest {
        val viewModel = viewModel()

        viewModel.onTempoChangeChange(20)

        viewModel.state.awaitValue { state -> state.preview?.steps?.map { it.bpm } == listOf(120, 140, 160) }
    }

    @Test
    fun `given increasing training when entering ending below start then unreachable error is shown without preview`() = runTest {
        val viewModel = viewModel()

        viewModel.onEndingChange(TrainingEditState.Ending.ByTempo(100))

        val state = viewModel.state.awaitValue { it.errors == setOf(TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE) }
        assertNull(state.preview)
        assertEquals(160.bpm, assertIs<TrainingValidState.Ending.ByTempo>(preferences.trainingState.value.ending).endingTempo)
    }

    @Test
    fun `given increasing training when switching to decreasing then ending tempo is mirrored below start`() = runTest {
        val viewModel = viewModel()

        viewModel.onModeSelect(TrainingEditState.TrainingMode.DECREASE_TEMPO)

        preferences.trainingState.flow.awaitValue { stored ->
            stored.mode == TrainingEditState.TrainingMode.DECREASE_TEMPO &&
                (stored.ending as? TrainingValidState.Ending.ByTempo)?.endingTempo == 80.bpm
        }
    }

    @Test
    fun `given reachable ending when switching mode then ending tempo is kept`() = runTest {
        val viewModel = viewModel()
        viewModel.onEndingChange(TrainingEditState.Ending.ByTempo(100))

        viewModel.onModeSelect(TrainingEditState.TrainingMode.DECREASE_TEMPO)

        val state = viewModel.state.awaitValue { it.mode == TrainingEditState.TrainingMode.DECREASE_TEMPO }
        assertEquals(100, state.endingByTempo.endingTempo)
    }

    @Test
    fun `given training screen when back is clicked then screen is popped`() {
        val viewModel = viewModel()

        viewModel.onBackClick()

        assertEquals(listOf(ScreenConfiguration.ClickTrackList), navigation.stack)
    }

    @Test
    fun `given training when changing starting tempo then it is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onStartingTempoChange(90)

        preferences.trainingState.flow.awaitValue { it.startingTempo == 90.bpm }
    }

    @Test
    fun `given training when entering invalid starting tempo then error is shown and nothing is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onStartingTempoChange(0)

        viewModel.state.awaitValue { it.errors == setOf(TrainingEditState.Error.STARTING_TEMPO) }
        assertEquals(120.bpm, preferences.trainingState.value.startingTempo)
    }

    @Test
    fun `given training when selecting mode then it is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onModeSelect(TrainingEditState.TrainingMode.DECREASE_TEMPO)

        preferences.trainingState.flow.awaitValue { it.mode == TrainingEditState.TrainingMode.DECREASE_TEMPO }
    }

    @Test
    fun `given measures segment when changing measures then they are persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onSegmentLengthChange(CueDuration.Measures(6))

        preferences.trainingState.flow.awaitValue { it.segmentLength == CueDuration.Measures(6) }
    }

    @Test
    fun `given measures segment when changing inactive lengths then they are kept in state`() = runTest {
        val viewModel = viewModel()

        viewModel.onSegmentLengthChange(CueDuration.Beats(3))
        viewModel.onSegmentLengthChange(CueDuration.Time(20.seconds))

        val state = viewModel.state.awaitValue { it.segmentLengthTime == CueDuration.Time(20.seconds) }
        assertEquals(CueDuration.Beats(3), state.segmentLengthBeats)
    }

    @Test
    fun `given training when switching segment length type then active length is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onSegmentLengthTypeChange(CueDuration.Type.BEATS)

        preferences.trainingState.flow.awaitValue { it.segmentLength.type == CueDuration.Type.BEATS }
    }

    @Test
    fun `given training when changing tempo change then it is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onTempoChangeChange(12)

        preferences.trainingState.flow.awaitValue { it.tempoChange == 12.bpm }
    }

    @Test
    fun `given tempo ending when changing ending tempo then it is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onEndingChange(TrainingEditState.Ending.ByTempo(200))

        preferences.trainingState.flow.awaitValue { (it.ending as? TrainingValidState.Ending.ByTempo)?.endingTempo == 200.bpm }
    }

    @Test
    fun `given tempo ending when changing time ending then it is kept in state`() = runTest {
        val viewModel = viewModel()

        viewModel.onEndingChange(TrainingEditState.Ending.ByTime(7.minutes))

        viewModel.state.awaitValue { it.endingByTime.duration == 7.minutes }
    }

    @Test
    fun `given training when switching ending kind then time ending is persisted`() = runTest {
        val viewModel = viewModel()

        viewModel.onEndingKindChange(TrainingEndingKind.BY_TIME)

        preferences.trainingState.flow.awaitValue { it.ending is TrainingValidState.Ending.ByTime }
    }

    @Test
    fun `given training when accepting then generated click track replaces training screen`() = runTest {
        val viewModel = viewModel()

        viewModel.onAcceptClick()

        val stack = navigation.stackFlow.awaitValue { it.last() is ScreenConfiguration.PlayClickTrack }
        val play = assertIs<ScreenConfiguration.PlayClickTrack>(stack.last())
        assertEquals(listOf(ScreenConfiguration.ClickTrackList, play), stack)
        val created = repository.getById(play.id).first()!!.value
        assertEquals("${Res.string.general_unnamed_training_click_track_template.key} 1", created.name)
        assertEquals(listOf(120, 125, 130, 135, 140, 145, 150, 155, 160), created.cues.map { it.bpm.value })
    }

    @Test
    fun `given preset when selecting it then stored state equals preset and preset matches`() = runTest {
        val viewModel = viewModel()

        viewModel.onPresetSelect(TrainingPreset.SPEED_BUILDER)

        val state = viewModel.state.awaitValue { it.matchingPreset == TrainingPreset.SPEED_BUILDER }
        assertEquals(TrainingRampShape.SAWTOOTH, state.rampShape)
        assertEquals(TrainingPreset.SPEED_BUILDER.state, preferences.trainingState.flow.first())
    }

    @Test
    fun `given selected preset when changing a value then no preset matches`() = runTest {
        val viewModel = viewModel()
        viewModel.onPresetSelect(TrainingPreset.WARM_UP)
        viewModel.state.awaitValue { it.matchingPreset == TrainingPreset.WARM_UP }

        viewModel.onTempoChangeChange(7)

        viewModel.state.awaitValue { it.tempoChange == 7 && it.matchingPreset == null }
    }

    @Test
    fun `given time signature change when changing it then it is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onTimeSignatureChange(TimeSignature(7, 8))

        preferences.trainingState.flow.awaitValue { it.timeSignature == TimeSignature(7, 8) }
    }

    @Test
    fun `given ramp shape change when selecting it then it is stored`() = runTest {
        val viewModel = viewModel()

        viewModel.onRampShapeSelect(TrainingRampShape.PYRAMID)

        preferences.trainingState.flow.awaitValue { it.rampShape == TrainingRampShape.PYRAMID }
    }

    @Test
    fun `given nothing playing when toggling preview then training preview starts`() {
        val viewModel = viewModel()

        viewModel.onPreviewToggle()

        val start = assertIs<FakePlayerServiceAccess.Call.Start>(player.calls.single())
        assertEquals(ClickTrackId.Builtin.TrainingPreview, start.id)
    }

    @Test
    fun `given preview playing when toggling preview then playback stops`() = runTest {
        val viewModel = viewModel()
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.TrainingPreview, PlayProgress(1.seconds))
        viewModel.state.awaitValue { it.isPreviewPlaying }

        viewModel.onPreviewToggle()

        assertEquals(FakePlayerServiceAccess.Call.Stop, player.calls.single())
    }

    @Test
    fun `given metronome playing when observing state then preview is not playing`() = runTest {
        val viewModel = viewModel()

        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1.seconds))

        viewModel.state.awaitValue { !it.isPreviewPlaying && it.previewProgress == null }
    }

    @Test
    fun `given preview playing when going back then playback stops`() = runTest {
        val viewModel = viewModel()
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.TrainingPreview, PlayProgress(1.seconds))
        viewModel.state.awaitValue { it.isPreviewPlaying }

        viewModel.onBackClick()

        assertEquals(FakePlayerServiceAccess.Call.Stop, player.calls.single())
    }
}
