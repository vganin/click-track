package com.vsevolodganin.clicktrack.training

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_training_click_track_template
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultBeatsDuration
import com.vsevolodganin.clicktrack.model.DefaultMeasuresDuration
import com.vsevolodganin.clicktrack.model.DefaultTimeDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.grabIf
import com.vsevolodganin.clicktrack.utils.optionalCast
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class TrainingViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val userPreferences: UserPreferencesRepository,
    private val stateValidator: TrainingStateValidator,
    private val newClickTrackNameSuggester: NewClickTrackNameSuggester,
    private val trainingClickTrackGenerator: TrainingClickTrackGenerator,
    private val stringResolver: StringResolver,
    private val playerServiceAccess: PlayerServiceAccess,
) : TrainingViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): TrainingViewModelImpl
    }

    private val scope = coroutineScope()

    private val _state: MutableStateFlow<TrainingEditState> = MutableStateFlow(
        userPreferences.trainingState.value.toEditState(),
    )

    override val state: StateFlow<TrainingEditState> = combine(_state, playerServiceAccess.playbackState()) { state, playbackState ->
        val isPreviewPlaying = playbackState?.id is ClickTrackId.Builtin.TrainingPreview
        state.copy(
            isPreviewPlaying = isPreviewPlaying,
            previewProgress = grabIf(isPreviewPlaying) { playbackState?.progress },
        )
    }.stateIn(scope, SharingStarted.Eagerly, _state.value)

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            _state
                .drop(1)
                .collect(::onTrainingStateChange)
        }
    }

    override fun onBackClick() {
        stopPreview()
        navigation.pop()
    }

    override fun onAcceptClick() {
        stopPreview()
        scope.launch {
            val trainingState = userPreferences.trainingState.flow.first()
            val suggestedName = newClickTrackNameSuggester.suggest(
                withContext(Dispatchers.Main) {
                    stringResolver.resolve(Res.string.general_unnamed_training_click_track_template)
                },
            )
            val newClickTrack = trainingClickTrackGenerator.generate(trainingState, suggestedName)
            val newClickTrackId = clickTrackRepository.insert(newClickTrack)

            withContext(Dispatchers.Main) {
                navigation.replaceCurrent(ScreenConfiguration.PlayClickTrack(newClickTrackId))
            }
        }
    }

    override fun onStartingTempoChange(startingTempo: Int) {
        reduceState { copy(startingTempo = startingTempo) }
    }

    override fun onModeSelect(mode: TrainingEditState.TrainingMode) {
        reduceState {
            val endingTempo = endingByTempo.endingTempo
            val reachableEndingByTempo = if (mode.canReach(from = startingTempo, to = endingTempo)) {
                endingByTempo
            } else {
                TrainingEditState.Ending.ByTempo((2 * startingTempo - endingTempo).coerceIn(BeatsPerMinute.VALID_TEMPO_RANGE))
            }
            copy(mode = mode, endingByTempo = reachableEndingByTempo)
        }
    }

    override fun onSegmentLengthChange(segmentLength: CueDuration) {
        reduceState {
            when (segmentLength) {
                is CueDuration.Beats -> copy(segmentLengthBeats = segmentLength)
                is CueDuration.Measures -> copy(segmentLengthMeasures = segmentLength)
                is CueDuration.Time -> copy(segmentLengthTime = segmentLength)
            }
        }
    }

    override fun onSegmentLengthTypeChange(segmentLengthType: CueDuration.Type) {
        reduceState { copy(activeSegmentLengthType = segmentLengthType) }
    }

    override fun onTempoChangeChange(tempoChange: Int) {
        reduceState { copy(tempoChange = tempoChange) }
    }

    override fun onEndingChange(ending: TrainingEditState.Ending) {
        reduceState {
            when (ending) {
                is TrainingEditState.Ending.ByTempo -> copy(endingByTempo = ending)
                is TrainingEditState.Ending.ByTime -> copy(endingByTime = ending)
            }
        }
    }

    override fun onEndingKindChange(endingKind: TrainingEndingKind) {
        reduceState { copy(activeEndingKind = endingKind) }
    }

    override fun onTimeSignatureChange(timeSignature: TimeSignature) {
        reduceState { copy(timeSignature = timeSignature) }
    }

    override fun onRampShapeSelect(rampShape: TrainingRampShape) {
        reduceState { copy(rampShape = rampShape) }
    }

    override fun onPresetSelect(preset: TrainingPreset) {
        reduceState { withValues(preset.state) }
    }

    override fun onPreviewToggle() {
        if (state.value.isPreviewPlaying) {
            playerServiceAccess.stop()
        } else if (_state.value.errors.isEmpty()) {
            playerServiceAccess.start(ClickTrackId.Builtin.TrainingPreview)
        }
    }

    private fun stopPreview() {
        if (state.value.isPreviewPlaying) {
            playerServiceAccess.stop()
        }
    }

    private fun onTrainingStateChange(trainingState: TrainingEditState?) {
        trainingState ?: return

        val stateValidationResult = stateValidator.validate(trainingState)

        stateValidationResult.persistableState?.let { persistableState ->
            userPreferences.trainingState.value = persistableState
        }

        reduceState {
            copy(
                errors = stateValidationResult.errors,
                preview = stateValidationResult.persistableState?.let(::buildPreview),
                matchingPreset = stateValidationResult.persistableState?.let(::matchingPreset),
            )
        }
    }

    private fun reduceState(reduce: TrainingEditState.() -> TrainingEditState) {
        _state.update { it.reduce() }
    }

    private fun TrainingValidState.toEditState(): TrainingEditState {
        val endingEditState = ending.toEditState()
        return TrainingEditState(
            startingTempo = startingTempo.value,
            mode = mode,
            activeSegmentLengthType = segmentLength.type,
            segmentLengthBeats = segmentLength.optionalCast<CueDuration.Beats>() ?: DefaultBeatsDuration,
            segmentLengthMeasures = segmentLength.optionalCast<CueDuration.Measures>() ?: DefaultMeasuresDuration,
            segmentLengthTime = segmentLength.optionalCast<CueDuration.Time>() ?: DefaultTimeDuration,
            tempoChange = tempoChange.value,
            activeEndingKind = endingEditState.kind,
            endingByTempo = endingEditState.optionalCast<TrainingEditState.Ending.ByTempo>() ?: DefaultEndingByTempo,
            endingByTime = endingEditState.optionalCast<TrainingEditState.Ending.ByTime>() ?: DefaultEndingByTime,
            errors = emptySet(),
            timeSignature = timeSignature,
            rampShape = rampShape,
            preview = buildPreview(this),
            matchingPreset = matchingPreset(this),
        )
    }

    private fun matchingPreset(trainingState: TrainingValidState): TrainingPreset? {
        return TrainingPreset.entries.find { it.state == trainingState }
    }

    private fun TrainingEditState.withValues(valid: TrainingValidState): TrainingEditState {
        val segmentLength = valid.segmentLength
        val withSegment = when (segmentLength) {
            is CueDuration.Beats -> copy(segmentLengthBeats = segmentLength)
            is CueDuration.Measures -> copy(segmentLengthMeasures = segmentLength)
            is CueDuration.Time -> copy(segmentLengthTime = segmentLength)
        }
        val withEnding = when (val ending = valid.ending.toEditState()) {
            is TrainingEditState.Ending.ByTempo -> withSegment.copy(endingByTempo = ending)
            is TrainingEditState.Ending.ByTime -> withSegment.copy(endingByTime = ending)
        }
        return withEnding.copy(
            startingTempo = valid.startingTempo.value,
            mode = valid.mode,
            activeSegmentLengthType = segmentLength.type,
            tempoChange = valid.tempoChange.value,
            activeEndingKind = valid.ending.kind,
            timeSignature = valid.timeSignature,
            rampShape = valid.rampShape,
        )
    }

    private fun buildPreview(trainingState: TrainingValidState): TrainingPreview {
        return trainingClickTrackGenerator.generate(trainingState, name = "").toTrainingPreview()
    }

    private fun TrainingValidState.Ending.toEditState(): TrainingEditState.Ending = when (this) {
        is TrainingValidState.Ending.ByTempo -> TrainingEditState.Ending.ByTempo(endingTempo.value)
        is TrainingValidState.Ending.ByTime -> TrainingEditState.Ending.ByTime(duration)
    }
}
