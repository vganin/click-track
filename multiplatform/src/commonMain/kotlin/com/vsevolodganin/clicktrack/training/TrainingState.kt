package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.EDITABLE_TIME_RANGE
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

    fun withMode(mode: TrainingMode) = copy(mode = mode).withModeFollowingTempos()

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

    private fun withModeFollowingTempos() = when {
        endingKind == TrainingEndingKind.BY_TIME -> this
        endingTempo < startingTempo -> copy(mode = TrainingMode.DECREASE_TEMPO)
        else -> copy(mode = TrainingMode.INCREASE_TEMPO)
    }

    companion object {
        val TEMPO_CHANGE_RANGE = 1..99
    }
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
        is TrainingValidState.Ending.ByTime -> settings.copy(endingTime = ending.duration.coerceIn(EDITABLE_TIME_RANGE))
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
