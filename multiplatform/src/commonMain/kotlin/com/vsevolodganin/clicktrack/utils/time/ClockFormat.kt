package com.vsevolodganin.clicktrack.utils.time

import kotlin.time.Duration

fun Duration.toClockString(): String = coerceAtLeast(Duration.ZERO).toComponents { hours, minutes, seconds, _ ->
    val paddedSeconds = seconds.toString().padStart(2, '0')
    if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$paddedSeconds" else "$minutes:$paddedSeconds"
}
