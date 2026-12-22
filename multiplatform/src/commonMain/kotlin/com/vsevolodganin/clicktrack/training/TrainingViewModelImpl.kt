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
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class TrainingViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val userPreferences: UserPreferencesRepository,
    private val newClickTrackNameSuggester: NewClickTrackNameSuggester,
    private val trainingClickTrackGenerator: TrainingClickTrackGenerator,
    private val stringResolver: StringResolver,
) : TrainingViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): TrainingViewModelImpl
    }

    private val scope = coroutineScope()

    private val defaultSettings = userPreferences.trainingState.defaultValue.toSettings()

    private val _state = MutableStateFlow(userPreferences.trainingState.value.toSettings().toState())

    override val state: StateFlow<TrainingState> = _state

    override fun onBackClick() = navigation.pop()

    override fun onCreateClick() {
        val cues = _state.value.clickTrack.cues
        scope.launch {
            val name = newClickTrackNameSuggester.suggest(
                withContext(Dispatchers.Main) {
                    stringResolver.resolve(Res.string.general_unnamed_training_click_track_template)
                },
            )
            val newClickTrackId = clickTrackRepository.insert(ClickTrack(name = name, cues = cues, loop = false))

            withContext(Dispatchers.Main) {
                navigation.replaceCurrent(ScreenConfiguration.PlayClickTrack(newClickTrackId))
            }
        }
    }

    override fun onStartingTempoChange(tempo: BeatsPerMinute) = update { withStartingTempo(tempo) }

    override fun onTempoChangeSet(tempoChange: BeatsPerMinute) = update { copy(tempoChange = tempoChange) }

    override fun onTempoChangeStep(steps: Int) = update { withTempoChangeSteppedBy(steps) }

    override fun onSegmentLengthChange(segmentLength: CueDuration) = update { copy(segmentLength = segmentLength) }

    override fun onSegmentLengthTypeChange(type: CueDuration.Type) = update { withSegmentLengthType(type) }

    override fun onEndingKindChange(kind: TrainingEndingKind) = update { withEndingKind(kind) }

    override fun onEndingTempoChange(tempo: BeatsPerMinute) = update { withEndingTempo(tempo) }

    override fun onEndingTimeChange(time: Duration) = update { copy(endingTime = time) }

    override fun onReset() = update { defaultSettings }

    private fun update(transform: TrainingSettings.() -> TrainingSettings) {
        val newSettings = _state.value.settings.transform()
        _state.value = newSettings.toState()
        userPreferences.trainingState.value = newSettings.toValidState()
    }

    private fun TrainingSettings.toState() = TrainingState(
        settings = this,
        clickTrack = trainingClickTrackGenerator.generate(toValidState(), name = ""),
        canReset = this != defaultSettings,
    )
}
