package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.interval
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

class CueLengthConverterTest {
    private val converter = CueLengthConverter()

    private fun convert(duration: CueDuration, type: CueDuration.Type, tempo: BeatsPerMinute = 120.bpm) =
        converter.convert(
            cueId = "cue",
            duration = duration,
            type = type,
            beatInterval = tempo.interval,
            timeSignature = TimeSignature(4, 4),
        )

    @Test
    fun `given longest time when switching to beats and bars and back then it returns`() {
        val time = CueDuration.Time(10.hours)

        val beats = convert(time, CueDuration.Type.BEATS)
        val bars = convert(beats, CueDuration.Type.MEASURES)
        val restored = convert(bars, CueDuration.Type.TIME)

        assertEquals(listOf(CueDuration.Beats(999), CueDuration.Measures(999), time), listOf(beats, bars, restored))
    }

    @Test
    fun `given beats edited after switching from time when switching back then edited beats are converted`() {
        convert(CueDuration.Time(10.hours), CueDuration.Type.BEATS)

        val converted = convert(CueDuration.Beats(20), CueDuration.Type.TIME)

        assertEquals(CueDuration.Time(10.seconds), converted)
    }

    @Test
    fun `given tempo changed after switching from time when switching back then beats are converted at new tempo`() {
        val beats = convert(CueDuration.Time(10.seconds), CueDuration.Type.BEATS)

        val converted = convert(beats, CueDuration.Type.TIME, tempo = 60.bpm)

        assertEquals(CueDuration.Time(20.seconds), converted)
    }
}
