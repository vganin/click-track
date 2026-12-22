package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

data class TrainingState(
    val settings: TrainingSettings,
    val clickTrack: ClickTrack,
    val canReset: Boolean,
)

data class TrainingSettings(
    val startingTempo: BeatsPerMinute,
    val mode: TrainingMode,
    val tempoChange: BeatsPerMinute,
    val segmentLength: CueDuration,
    val endingKind: TrainingEndingKind,
    val endingTempo: BeatsPerMinute = 160.bpm,
    val endingTime: Duration = 4.minutes,
) {
    fun withStartingTempo(tempo: BeatsPerMinute) = copy(startingTempo = tempo).withModeFollowingTempos()

    fun withEndingTempo(tempo: BeatsPerMinute) = copy(endingTempo = tempo).withModeFollowingTempos()

    fun withEndingKind(kind: TrainingEndingKind) = copy(endingKind = kind).withModeFollowingTempos()

    fun withTempoChangeSteppedBy(steps: Int): TrainingSettings {
        val newChange = tempoChange.value + steps
        return when {
            newChange >= 1 -> copy(tempoChange = newChange.coerceAtMost(TEMPO_CHANGE_RANGE.last).bpm)
            endingKind == TrainingEndingKind.BY_TIME -> copy(mode = mode.opposite)
            else -> this
        }
    }

    fun withSegmentLengthType(type: CueDuration.Type): TrainingSettings = if (type == segmentLength.type) {
        this
    } else {
        copy(
            segmentLength = when (type) {
                CueDuration.Type.MEASURES -> CueDuration.Measures(4)
                CueDuration.Type.BEATS -> CueDuration.Beats(16)
                CueDuration.Type.TIME -> CueDuration.Time(10.seconds)
            },
        )
    }

    fun withEndingTimeSteppedUp() = copy(
        endingTime = endingTime + if (endingTime < COARSE_ENDING_TIME_STEP) FINE_ENDING_TIME_STEP else COARSE_ENDING_TIME_STEP,
    )

    fun withEndingTimeSteppedDown() = copy(
        endingTime = if (endingTime > COARSE_ENDING_TIME_STEP) {
            (endingTime - COARSE_ENDING_TIME_STEP).coerceAtLeast(COARSE_ENDING_TIME_STEP)
        } else {
            (endingTime - FINE_ENDING_TIME_STEP).coerceAtLeast(MIN_ENDING_TIME)
        },
    )

    private fun withModeFollowingTempos() = when {
        endingKind == TrainingEndingKind.BY_TIME -> this
        endingTempo < startingTempo -> copy(mode = TrainingMode.DECREASE_TEMPO)
        else -> copy(mode = TrainingMode.INCREASE_TEMPO)
    }

    companion object {
        val TEMPO_CHANGE_RANGE = 1..99
        val MIN_ENDING_TIME = 1.seconds
        private val FINE_ENDING_TIME_STEP = 1.seconds
        private val COARSE_ENDING_TIME_STEP = 10.seconds
    }
}

private val TrainingMode.opposite
    get() = when (this) {
        TrainingMode.INCREASE_TEMPO -> TrainingMode.DECREASE_TEMPO
        TrainingMode.DECREASE_TEMPO -> TrainingMode.INCREASE_TEMPO
    }

fun TrainingValidState.toSettings(): TrainingSettings {
    val settings = TrainingSettings(
        startingTempo = startingTempo,
        mode = mode,
        tempoChange = tempoChange,
        segmentLength = segmentLength,
        endingKind = ending.kind,
    )
    return when (ending) {
        is TrainingValidState.Ending.ByTempo -> settings.withEndingTempo(ending.endingTempo)
        is TrainingValidState.Ending.ByTime -> settings.copy(endingTime = ending.duration.coerceAtLeast(TrainingSettings.MIN_ENDING_TIME))
    }
}

fun TrainingSettings.toValidState() = TrainingValidState(
    startingTempo = startingTempo,
    mode = mode,
    segmentLength = segmentLength,
    tempoChange = tempoChange,
    ending = when (endingKind) {
        TrainingEndingKind.BY_TEMPO -> TrainingValidState.Ending.ByTempo(endingTempo)
        TrainingEndingKind.BY_TIME -> TrainingValidState.Ending.ByTime(endingTime)
    },
)
