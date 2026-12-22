package com.vsevolodganin.clicktrack.model

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

val EDITABLE_TIME_RANGE = 1.seconds..10.hours

fun CueDuration.convertedTo(type: CueDuration.Type, tempo: BeatsPerMinute, timeSignature: TimeSignature): CueDuration {
    if (type == this.type) return this
    val time = asTimeGiven(tempo, timeSignature)
    val beats = time / tempo.interval
    return when (type) {
        CueDuration.Type.BEATS -> CueDuration.Beats(beats.roundToInt().coerceAtLeast(1))
        CueDuration.Type.MEASURES -> CueDuration.Measures((beats / timeSignature.noteCount.coerceAtLeast(1)).roundToInt().coerceAtLeast(1))
        CueDuration.Type.TIME -> CueDuration.Time(time.toDouble(DurationUnit.SECONDS).roundToInt().seconds.coerceIn(EDITABLE_TIME_RANGE))
    }
}

fun CueDuration.steppedBy(steps: Int): CueDuration = when (this) {
    is CueDuration.Beats -> CueDuration.Beats((value + steps).coerceAtLeast(1))
    is CueDuration.Measures -> CueDuration.Measures((value + steps).coerceAtLeast(1))
    is CueDuration.Time -> CueDuration.Time(value.steppedBySeconds(steps))
}

fun Duration.steppedBySeconds(steps: Int): Duration = when {
    steps > 0 && this >= EDITABLE_TIME_RANGE.endInclusive -> this
    steps < 0 && this <= EDITABLE_TIME_RANGE.start -> this
    else -> (this + steps.seconds).coerceIn(EDITABLE_TIME_RANGE)
}

fun CueDuration.withCount(count: Int): CueDuration = when (this) {
    is CueDuration.Beats -> CueDuration.Beats(count.coerceAtLeast(1))
    is CueDuration.Measures -> CueDuration.Measures(count.coerceAtLeast(1))
    is CueDuration.Time -> CueDuration.Time(count.seconds.coerceIn(EDITABLE_TIME_RANGE))
}
