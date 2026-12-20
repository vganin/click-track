package com.vsevolodganin.clicktrack.calibration

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

fun tapDeviation(position: Duration, beatInterval: Duration): Duration {
    val interval = beatInterval.inWholeNanoseconds
    val intoBeat = position.inWholeNanoseconds.mod(interval)
    return (if (intoBeat * 2 >= interval) intoBeat - interval else intoBeat).nanoseconds
}

fun measuredVisualOffset(currentOffset: Duration, deviations: List<Duration>): Duration? {
    if (deviations.isEmpty()) return null
    val sorted = deviations.sorted()
    val middle = sorted.size / 2
    val median = if (sorted.size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2 else sorted[middle]
    return (currentOffset + median).coerceIn(-MAX_VISUAL_OFFSET, MAX_VISUAL_OFFSET)
}

val MAX_VISUAL_OFFSET: Duration = 500.milliseconds

const val CALIBRATION_TAP_COUNT = 8
