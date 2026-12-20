package com.vsevolodganin.clicktrack.calibration

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class VisualOffsetMeasurementTest {
    @Test
    fun `given tap shortly after a beat when measuring deviation then it is positive`() {
        val position = 2.seconds + 40.milliseconds

        val deviation = tapDeviation(position, beatInterval = 500.milliseconds)

        assertEquals(40.milliseconds, deviation)
    }

    @Test
    fun `given tap shortly before a beat when measuring deviation then it is negative`() {
        val position = 1.seconds + 470.milliseconds

        val deviation = tapDeviation(position, beatInterval = 500.milliseconds)

        assertEquals((-30).milliseconds, deviation)
    }

    @Test
    fun `given tap before playback position zero when measuring deviation then it wraps around the beat`() {
        val position = (-20).milliseconds

        val deviation = tapDeviation(position, beatInterval = 500.milliseconds)

        assertEquals((-20).milliseconds, deviation)
    }

    @Test
    fun `given deviations with an outlier when measuring offset then median is added to current offset`() {
        val deviations = listOf(30, 35, 400, 32, 28).map { it.milliseconds }

        val offset = measuredVisualOffset(currentOffset = 10.milliseconds, deviations = deviations)

        assertEquals(42.milliseconds, offset)
    }

    @Test
    fun `given even number of deviations when measuring offset then middle values are averaged`() {
        val deviations = listOf(10, 20, 30, 40).map { it.milliseconds }

        val offset = measuredVisualOffset(currentOffset = Duration.ZERO, deviations = deviations)

        assertEquals(25.milliseconds, offset)
    }

    @Test
    fun `given huge deviations when measuring offset then it is clamped`() {
        val deviations = listOf(1.seconds)

        val offset = measuredVisualOffset(currentOffset = 300.milliseconds, deviations = deviations)

        assertEquals(MAX_VISUAL_OFFSET, offset)
    }

    @Test
    fun `given no deviations when measuring offset then there is no result`() {
        val deviations = emptyList<Duration>()

        val offset = measuredVisualOffset(currentOffset = Duration.ZERO, deviations = deviations)

        assertEquals(null, offset)
    }
}
