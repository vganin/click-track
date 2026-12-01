package com.vsevolodganin.clicktrack.testutil

import org.robolectric.shadows.ShadowLooper
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

fun awaitOnMainLooper(timeout: Duration = 10.seconds, condition: () -> Boolean) {
    val deadline = TimeSource.Monotonic.markNow() + timeout
    while (true) {
        ShadowLooper.idleMainLooper()
        if (condition()) return
        check(deadline.hasNotPassedNow()) { "Condition was not met in $timeout" }
        Thread.sleep(10)
    }
}
