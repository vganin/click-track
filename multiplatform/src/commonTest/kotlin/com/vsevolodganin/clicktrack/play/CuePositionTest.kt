package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.list.summary
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class CuePositionTest {
    private val summary = ClickTrack(
        name = "Track",
        cues = listOf(
            Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(2)),
            Cue(bpm = 120.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(4)),
        ),
        loop = false,
    ).summary()

    @Test
    fun `given no position when computing cue position then first cue is shown without active beat`() {
        val position = summary.cuePositionAt(null)

        assertEquals(CuePosition(cueIndex = 0, bar = 1, barCount = 2, beat = null, elapsedSeconds = 0, secondsLeftInCue = 8), position)
    }

    @Test
    fun `given position in second bar of first cue when computing cue position then bar and beat follow it`() {
        val position = summary.cuePositionAt(5.5.seconds)

        assertEquals(CuePosition(cueIndex = 0, bar = 2, barCount = 2, beat = 1, elapsedSeconds = 5, secondsLeftInCue = 2), position)
    }

    @Test
    fun `given position in second cue when computing cue position then it uses that cue tempo and meter`() {
        val position = summary.cuePositionAt(9.75.seconds)

        assertEquals(CuePosition(cueIndex = 1, bar = 2, barCount = 4, beat = 0, elapsedSeconds = 9, secondsLeftInCue = 4), position)
    }

    @Test
    fun `given position past the end when computing cue position then it wraps around`() {
        val position = summary.cuePositionAt(14.seconds + 500.milliseconds)

        assertEquals(0, position?.cueIndex)
    }

    @Test
    fun `given empty click track when computing cue position then there is none`() {
        val position = ClickTrack("Empty", emptyList(), loop = false).summary().cuePositionAt(1.seconds)

        assertNull(position)
    }

    @Test
    fun `given position halfway through second cue when computing cue fraction then it is one half`() {
        val fraction = summary.cueFractionAt(11.seconds)

        assertEquals(0.5f, fraction)
    }

    @Test
    fun `given position early in second cue when finding previous cue start then first cue start is returned`() {
        val start = summary.previousCueStart(9.seconds)

        assertEquals(0.seconds, start)
    }

    @Test
    fun `given position late in second cue when finding previous cue start then second cue start is returned`() {
        val start = summary.previousCueStart(12.seconds)

        assertEquals(8.seconds, start)
    }

    @Test
    fun `given position in first cue when finding next cue start then second cue start is returned`() {
        val start = summary.nextCueStart(3.seconds)

        assertEquals(8.seconds, start)
    }

    @Test
    fun `given position in last cue when finding next cue start then there is none`() {
        val start = summary.nextCueStart(12.seconds)

        assertNull(start)
    }

    @Test
    fun `given position at second cue start when computing fraction of track then it is its share of the length`() {
        val fraction = summary.fractionOf(8.seconds)

        assertEquals(8.0 / 14.0, fraction)
    }
}
