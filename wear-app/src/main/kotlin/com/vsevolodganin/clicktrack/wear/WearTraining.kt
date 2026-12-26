package com.vsevolodganin.clicktrack.wear

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_training_click_track_template
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.metronome.BpmMeter
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.steppedBy
import com.vsevolodganin.clicktrack.model.steppedBySeconds
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.training.TrainingClickTrackGenerator
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import com.vsevolodganin.clicktrack.training.TrainingValidState
import com.vsevolodganin.clicktrack.training.toSettings
import com.vsevolodganin.clicktrack.training.toValidState
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@SingleIn(ApplicationScope::class)
@Inject
class WearTraining(
    private val userPreferences: UserPreferencesRepository,
    private val generator: TrainingClickTrackGenerator,
    private val editor: ClickTrackEditor,
    private val bpmMeter: BpmMeter,
    private val stringResolver: StringResolver,
) {
    private var lastSettings: TrainingSettings? = null

    val state: Flow<WearTrainingState> = userPreferences.trainingState.flow.map {
        WearTrainingState(it.toSettingsWithBothEndings(), generator.generate(it, name = ""))
    }

    fun change(value: TrainingValue, difference: Int) = edit { it.changed(value, difference) }

    fun switchMode(value: TrainingValue) = when (value) {
        TrainingValue.STARTING_TEMPO -> tapTempo()
        TrainingValue.TEMPO_CHANGE -> edit(TrainingSettings::withOtherMode)
        TrainingValue.SEGMENT_LENGTH -> edit(TrainingSettings::withNextLengthUnit)
        TrainingValue.ENDING -> edit(TrainingSettings::withOtherEnding)
    }

    suspend fun createClickTrack(): ClickTrackId.Database = editor.create(
        template = stringResolver.resolve(Res.string.general_unnamed_training_click_track_template),
        cues = generator.generate(userPreferences.trainingState.value, name = "").cues,
    )

    private fun tapTempo() {
        bpmMeter.addTap()
        bpmMeter.calculateBpm()?.let { bpm -> edit { it.withStartingTempo(bpm) } }
    }

    private fun edit(transform: (TrainingSettings) -> TrainingSettings) {
        val settings = transform(userPreferences.trainingState.value.toSettingsWithBothEndings())
        lastSettings = settings
        userPreferences.trainingState.value = settings.toValidState()
    }

    private fun TrainingValidState.toSettingsWithBothEndings(): TrainingSettings {
        val settings = toSettings()
        val last = lastSettings ?: return settings
        return when (settings.endingKind) {
            TrainingEndingKind.BY_TEMPO -> settings.copy(endingTime = last.endingTime)
            TrainingEndingKind.BY_TIME -> settings.copy(endingTempo = last.endingTempo)
        }
    }
}

data class WearTrainingState(val settings: TrainingSettings, val clickTrack: ClickTrack)

enum class TrainingValue {
    STARTING_TEMPO,
    TEMPO_CHANGE,
    SEGMENT_LENGTH,
    ENDING,
}

fun TrainingSettings.changed(value: TrainingValue, difference: Int): TrainingSettings {
    val offset = BeatsPerMinuteOffset(difference)
    return when (value) {
        TrainingValue.STARTING_TEMPO -> withStartingTempo(startingTempo + offset)
        TrainingValue.TEMPO_CHANGE -> copy(tempoChange = (tempoChange.value + difference).coerceIn(TrainingSettings.TEMPO_CHANGE_RANGE).bpm)
        TrainingValue.SEGMENT_LENGTH -> copy(segmentLength = segmentLength.steppedBy(difference))
        TrainingValue.ENDING -> when (endingKind) {
            TrainingEndingKind.BY_TEMPO -> withEndingTempo(endingTempo + offset)
            TrainingEndingKind.BY_TIME -> copy(endingTime = endingTime.steppedBySeconds(difference))
        }
    }
}

private fun TrainingSettings.withOtherMode() = withMode(TrainingMode.entries.first { it != mode })

private fun TrainingSettings.withOtherEnding() = withEndingKind(TrainingEndingKind.entries.first { it != endingKind })

private fun TrainingSettings.withNextLengthUnit(): TrainingSettings {
    val types = CueDuration.Type.entries
    return withSegmentLengthType(types[(types.indexOf(segmentLength.type) + 1) % types.size])
}
