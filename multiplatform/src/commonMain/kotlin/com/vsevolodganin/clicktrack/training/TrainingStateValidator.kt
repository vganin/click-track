package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.common.BpmValidator
import dev.zacsweers.metro.Inject

@Inject
class TrainingStateValidator(
    private val bpmValidator: BpmValidator,
) {
    class ValidationResult(
        val persistableState: TrainingValidState?,
        val errors: Set<TrainingEditState.Error>,
    )

    fun validate(state: TrainingEditState): ValidationResult {
        val startingTempoValidationResult = bpmValidator.validate(state.startingTempo)
        val tempoChangeValidationResult = bpmValidator.validate(state.tempoChange)
        val endingByTempoValidationResult = bpmValidator.validate(state.endingByTempo.endingTempo)

        val errors = buildSet {
            if (startingTempoValidationResult.hasError) {
                this += TrainingEditState.Error.STARTING_TEMPO
            }

            if (tempoChangeValidationResult.hasError) {
                this += TrainingEditState.Error.TEMPO_CHANGE
            }

            if (endingByTempoValidationResult.hasError && state.activeEndingKind == TrainingEndingKind.BY_TEMPO) {
                this += TrainingEditState.Error.ENDING_TEMPO
            }

            if (
                state.activeEndingKind == TrainingEndingKind.BY_TEMPO &&
                !startingTempoValidationResult.hasError &&
                !endingByTempoValidationResult.hasError &&
                !state.mode.canReach(from = state.startingTempo, to = state.endingByTempo.endingTempo)
            ) {
                this += TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE
            }
        }

        return if (errors.isNotEmpty()) {
            ValidationResult(
                persistableState = null,
                errors = errors,
            )
        } else {
            ValidationResult(
                persistableState = TrainingValidState(
                    startingTempo = startingTempoValidationResult.coercedBpm,
                    mode = state.mode,
                    segmentLength = state.segmentLength,
                    tempoChange = tempoChangeValidationResult.coercedBpm,
                    ending = when (state.activeEndingKind) {
                        TrainingEndingKind.BY_TEMPO -> TrainingValidState.Ending.ByTempo(endingByTempoValidationResult.coercedBpm)
                        TrainingEndingKind.BY_TIME -> TrainingValidState.Ending.ByTime(state.endingByTime.duration)
                    },
                    timeSignature = state.timeSignature,
                    rampShape = state.rampShape,
                ),
                errors = errors,
            )
        }
    }
}

fun TrainingEditState.TrainingMode.canReach(from: Int, to: Int): Boolean = when (this) {
    TrainingEditState.TrainingMode.INCREASE_TEMPO -> to > from
    TrainingEditState.TrainingMode.DECREASE_TEMPO -> to < from
}
