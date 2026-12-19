package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.training.TrainingEditState.TrainingMode
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

enum class TrainingPreset(val state: TrainingValidState) {
    WARM_UP(
        TrainingValidState(
            startingTempo = 60.bpm,
            mode = TrainingMode.INCREASE_TEMPO,
            segmentLength = CueDuration.Measures(2),
            tempoChange = 4.bpm,
            ending = TrainingValidState.Ending.ByTempo(100.bpm),
        ),
    ),
    SPEED_BUILDER(
        TrainingValidState(
            startingTempo = 90.bpm,
            mode = TrainingMode.INCREASE_TEMPO,
            segmentLength = CueDuration.Measures(4),
            tempoChange = 5.bpm,
            ending = TrainingValidState.Ending.ByTempo(140.bpm),
            rampShape = TrainingRampShape.SAWTOOTH,
        ),
    ),
    ENDURANCE(
        TrainingValidState(
            startingTempo = 140.bpm,
            mode = TrainingMode.INCREASE_TEMPO,
            segmentLength = CueDuration.Time(30.seconds),
            tempoChange = 2.bpm,
            ending = TrainingValidState.Ending.ByTime(5.minutes),
        ),
    ),
    SLOW_DOWN(
        TrainingValidState(
            startingTempo = 160.bpm,
            mode = TrainingMode.DECREASE_TEMPO,
            segmentLength = CueDuration.Measures(2),
            tempoChange = 10.bpm,
            ending = TrainingValidState.Ending.ByTempo(100.bpm),
        ),
    ),
    PYRAMID(
        TrainingValidState(
            startingTempo = 100.bpm,
            mode = TrainingMode.INCREASE_TEMPO,
            segmentLength = CueDuration.Measures(2),
            tempoChange = 10.bpm,
            ending = TrainingValidState.Ending.ByTempo(150.bpm),
            rampShape = TrainingRampShape.PYRAMID,
        ),
    ),
}
