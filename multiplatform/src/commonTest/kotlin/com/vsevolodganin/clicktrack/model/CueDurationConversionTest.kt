package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class CueDurationConversionTest {
    private val timeSignature = TimeSignature(3, 4)

    @Test
    fun `given bars when converting to beats then beats of all bars are counted`() {
        val duration = CueDuration.Measures(4)

        val converted = duration.convertedTo(CueDuration.Type.BEATS, beatInterval = 90.bpm.interval, timeSignature = timeSignature)

        assertEquals(CueDuration.Beats(12), converted)
    }

    @Test
    fun `given bars when converting to time then playing time is rounded to seconds`() {
        val duration = CueDuration.Measures(4)

        val converted = duration.convertedTo(CueDuration.Type.TIME, beatInterval = 100.bpm.interval, timeSignature = timeSignature)

        assertEquals(CueDuration.Time(7.seconds), converted)
    }

    @Test
    fun `given time when converting to bars then nearest bar count is used`() {
        val duration = CueDuration.Time(9.seconds)

        val converted = duration.convertedTo(CueDuration.Type.MEASURES, beatInterval = 60.bpm.interval, timeSignature = timeSignature)

        assertEquals(CueDuration.Measures(3), converted)
    }

    @Test
    fun `given one beat when converting to bars then one bar is used`() {
        val duration = CueDuration.Beats(1)

        val converted = duration.convertedTo(CueDuration.Type.MEASURES, beatInterval = 60.bpm.interval, timeSignature = timeSignature)

        assertEquals(CueDuration.Measures(1), converted)
    }

    @Test
    fun `given shortest durations when stepping down then they stay the same`() {
        val durations = listOf(CueDuration.Beats(1), CueDuration.Measures(1), CueDuration.Time(1.seconds))

        val stepped = durations.map { it.steppedBy(-1) }

        assertEquals(durations, stepped)
    }

    @Test
    fun `given durations when stepping up then they grow by one unit`() {
        val durations = listOf(CueDuration.Beats(1), CueDuration.Measures(1), CueDuration.Time(1.seconds))

        val stepped = durations.map { it.steppedBy(1) }

        assertEquals(listOf(CueDuration.Beats(2), CueDuration.Measures(2), CueDuration.Time(2.seconds)), stepped)
    }

    @Test
    fun `given durations when setting count then unit is kept`() {
        val durations = listOf(CueDuration.Beats(1), CueDuration.Measures(1), CueDuration.Time(1.seconds))

        val counted = durations.map { it.withCount(90) }

        assertEquals(listOf(CueDuration.Beats(90), CueDuration.Measures(90), CueDuration.Time(90.seconds)), counted)
    }

    @Test
    fun `given durations when setting count to zero then shortest durations are picked`() {
        val durations = listOf(CueDuration.Beats(4), CueDuration.Measures(4), CueDuration.Time(4.seconds))

        val counted = durations.map { it.withCount(0) }

        assertEquals(listOf(CueDuration.Beats(1), CueDuration.Measures(1), CueDuration.Time(1.seconds)), counted)
    }

    @Test
    fun `given times near the longest one when stepping up then they stop at ten hours`() {
        val times = listOf(10.hours - 2.seconds, 10.hours - 500.milliseconds, 10.hours)

        val stepped = times.map { it.steppedBySeconds(1) }

        assertEquals(listOf(10.hours - 1.seconds, 10.hours, 10.hours), stepped)
    }

    @Test
    fun `given time over the longest one when stepping then up keeps it and down brings it into range`() {
        val time = 12.hours

        val stepped = listOf(time.steppedBySeconds(1), time.steppedBySeconds(-1))

        assertEquals(listOf(12.hours, 10.hours), stepped)
    }

    @Test
    fun `given very long cue when converting to time then it is ten hours`() {
        val duration = CueDuration.Measures(999)

        val converted = duration.convertedTo(CueDuration.Type.TIME, beatInterval = 1.bpm.interval, timeSignature = timeSignature)

        assertEquals(CueDuration.Time(10.hours), converted)
    }

    @Test
    fun `given durations when setting count over the range then longest durations are picked`() {
        val durations = listOf(CueDuration.Beats(4), CueDuration.Measures(4), CueDuration.Time(4.seconds))

        val counted = durations.map { it.withCount(99 * 3600) }

        assertEquals(listOf(CueDuration.Beats(999), CueDuration.Measures(999), CueDuration.Time(10.hours)), counted)
    }

    @Test
    fun `given extreme lengths when converting at any tempo then results stay in range of their unit`() {
        val durations = listOf(
            CueDuration.Time(1.seconds),
            CueDuration.Time(10.hours),
            CueDuration.Beats(1),
            CueDuration.Beats(999),
            CueDuration.Measures(1),
            CueDuration.Measures(999),
        )
        val tempos = listOf(1.bpm, 120.bpm, 999.bpm)

        val converted = durations.flatMap { duration ->
            tempos.flatMap { tempo -> CueDuration.Type.entries.map { duration.convertedTo(it, tempo.interval, timeSignature) } }
        }

        val outOfRange = converted.filterNot {
            when (it) {
                is CueDuration.Beats -> it.value in 1..999
                is CueDuration.Measures -> it.value in 1..999
                is CueDuration.Time -> it.value in 1.seconds..10.hours
            }
        }
        assertEquals(emptyList(), outOfRange)
    }

    @Test
    fun `given longest time when converting to counts then they are the largest ones`() {
        val duration = CueDuration.Time(10.hours)

        val converted = listOf(CueDuration.Type.BEATS, CueDuration.Type.MEASURES).map {
            duration.convertedTo(it, 120.bpm.interval, timeSignature)
        }

        assertEquals(listOf(CueDuration.Beats(999), CueDuration.Measures(999)), converted)
    }

    @Test
    fun `given largest counts when stepping up then they stay the same`() {
        val durations = listOf(CueDuration.Beats(999), CueDuration.Measures(999))

        val stepped = durations.map { it.steppedBy(1) }

        assertEquals(durations, stepped)
    }
}
