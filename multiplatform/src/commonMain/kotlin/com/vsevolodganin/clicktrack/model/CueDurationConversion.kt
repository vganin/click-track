package com.vsevolodganin.clicktrack.model

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

val EDITABLE_COUNT_RANGE = 1..999
val EDITABLE_TIME_RANGE = 1.seconds..10.hours

fun CueDuration.convertedTo(type: CueDuration.Type, beatInterval: Duration, timeSignature: TimeSignature): CueDuration {
    if (type == this.type) return this
    val time = asTimeGiven(beatInterval, timeSignature)
    val beats = time / beatInterval
    return when (type) {
        CueDuration.Type.BEATS -> CueDuration.Beats(beats.roundToInt().coerceIn(EDITABLE_COUNT_RANGE))
        CueDuration.Type.MEASURES -> CueDuration.Measures(
            (beats / timeSignature.noteCount.coerceAtLeast(1)).roundToInt().coerceIn(EDITABLE_COUNT_RANGE),
        )
        CueDuration.Type.TIME -> CueDuration.Time(time.toDouble(DurationUnit.SECONDS).roundToInt().seconds.coerceIn(EDITABLE_TIME_RANGE))
    }
}

fun CueDuration.steppedBy(steps: Int): CueDuration = when (this) {
    is CueDuration.Beats -> CueDuration.Beats(value.steppedByCount(steps))
    is CueDuration.Measures -> CueDuration.Measures(value.steppedByCount(steps))
    is CueDuration.Time -> CueDuration.Time(value.steppedBySeconds(steps))
}

private fun Int.steppedByCount(steps: Int): Int = when {
    steps > 0 && this >= EDITABLE_COUNT_RANGE.last -> this
    steps < 0 && this <= EDITABLE_COUNT_RANGE.first -> this
    else -> (this + steps).coerceIn(EDITABLE_COUNT_RANGE)
}

fun Duration.steppedBySeconds(steps: Int): Duration = when {
    steps > 0 && this >= EDITABLE_TIME_RANGE.endInclusive -> this
    steps < 0 && this <= EDITABLE_TIME_RANGE.start -> this
    else -> (this + steps.seconds).coerceIn(EDITABLE_TIME_RANGE)
}

fun CueDuration.withCount(count: Int): CueDuration = when (this) {
    is CueDuration.Beats -> CueDuration.Beats(count.coerceIn(EDITABLE_COUNT_RANGE))
    is CueDuration.Measures -> CueDuration.Measures(count.coerceIn(EDITABLE_COUNT_RANGE))
    is CueDuration.Time -> CueDuration.Time(count.seconds.coerceIn(EDITABLE_TIME_RANGE))
}
