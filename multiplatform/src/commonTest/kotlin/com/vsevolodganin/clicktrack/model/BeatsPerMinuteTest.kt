package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class BeatsPerMinuteTest {
    @Test
    fun `given value below range when constructing then it fails`() {
        val value = 0

        assertFailsWith<IllegalArgumentException> { BeatsPerMinute(value) }
    }

    @Test
    fun `given value above range when constructing then it fails`() {
        val value = 1000

        assertFailsWith<IllegalArgumentException> { BeatsPerMinute(value) }
    }

    @Test
    fun `given values in and out of range when converting with bpm extension then values are coerced`() {
        val values = listOf(-5, 0, 120, 5000)

        val result = values.map { it.bpm }

        assertEquals(listOf(BeatsPerMinute.MIN, BeatsPerMinute.MIN, BeatsPerMinute(120), BeatsPerMinute.MAX), result)
    }

    @Test
    fun `given valid range when reading min and max then they match range bounds`() {
        val range = BeatsPerMinute.VALID_TEMPO_RANGE

        val bounds = BeatsPerMinute.MIN.value..BeatsPerMinute.MAX.value

        assertEquals(range, bounds)
    }

    @Test
    fun `given two tempos when comparing then order follows value`() {
        val slow = 60.bpm
        val fast = 120.bpm

        val result = listOf(slow.compareTo(fast), fast.compareTo(slow), slow.compareTo(60.bpm))

        assertEquals(listOf(-1, 1, 0), result)
    }

    @Test
    fun `given two tempos when adding and subtracting then result is coerced`() {
        val tempo = 900.bpm

        val result = listOf(120.bpm + 60.bpm, 120.bpm - 60.bpm, tempo + tempo, 60.bpm - 120.bpm)

        assertEquals(listOf(180.bpm, 60.bpm, BeatsPerMinute.MAX, BeatsPerMinute.MIN), result)
    }

    @Test
    fun `given tempo and offset when adding and subtracting then result is coerced`() {
        val tempo = 120.bpm

        val result = listOf(
            tempo + BeatsPerMinuteOffset(10),
            tempo - BeatsPerMinuteOffset(10),
            10.bpm + BeatsPerMinuteOffset(-100),
            10.bpm - BeatsPerMinuteOffset(100),
        )

        assertEquals(listOf(130.bpm, 110.bpm, BeatsPerMinute.MIN, BeatsPerMinute.MIN), result)
    }

    @Test
    fun `given tempo when reading interval then it is one minute divided by value`() {
        val tempos = listOf(120.bpm, 60.bpm)

        val result = tempos.map { it.interval }

        assertEquals(listOf(500.milliseconds, 1.seconds), result)
    }

    @Test
    fun `given beat count and timelapse when creating tempo then it is computed and coerced`() {
        val inputs = listOf(2 to 1.seconds, 1 to 1.seconds, 100 to 1.seconds)

        val result = inputs.map { (beatCount, timelapse) -> BeatsPerMinute(beatCount, timelapse) }

        assertEquals(listOf(120.bpm, 60.bpm, BeatsPerMinute.MAX), result)
    }
}
