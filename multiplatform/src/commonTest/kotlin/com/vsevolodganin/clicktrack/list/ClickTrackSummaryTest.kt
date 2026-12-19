package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class ClickTrackSummaryTest {
    private val ramp = ClickTrack(
        name = "Ramp",
        cues = listOf(
            Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(10.seconds)),
            Cue(bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(30.seconds)),
        ),
        loop = false,
    )

    @Test
    fun `given cues when summarizing then duration tempo range and meter are computed`() {
        val clickTrack = ramp

        val summary = clickTrack.summary()

        assertEquals(40.seconds, summary.duration)
        assertEquals(60.bpm, summary.minBpm)
        assertEquals(120.bpm, summary.maxBpm)
        assertEquals(TimeSignature(4, 4), summary.timeSignature)
        assertEquals(2, summary.cueCount)
        assertEquals(listOf(Duration.ZERO, 10.seconds), summary.segments.map { it.start })
    }

    @Test
    fun `given cues with different time signatures when summarizing then meter is mixed`() {
        val sevenEight = Cue(bpm = 90.bpm, timeSignature = TimeSignature(7, 8), duration = CueDuration.Beats(7))
        val clickTrack = ramp.copy(cues = ramp.cues + sevenEight)

        val summary = clickTrack.summary()

        assertEquals(null, summary.timeSignature)
        assertEquals(true, summary.hasMixedTimeSignatures)
    }

    @Test
    fun `given tempo offset when summarizing then segment tempos include it`() {
        val clickTrack = ramp.copy(tempoOffset = BeatsPerMinuteOffset(5))

        val summary = clickTrack.summary()

        assertEquals(listOf(65.bpm, 125.bpm), summary.segments.map { it.bpm })
    }

    @Test
    fun `given no cues when summarizing then summary is empty`() {
        val clickTrack = ramp.copy(cues = emptyList())

        val summary = clickTrack.summary()

        assertEquals(Duration.ZERO, summary.duration)
        assertEquals(null, summary.minBpm)
        assertEquals(false, summary.hasMixedTimeSignatures)
        assertEquals(null, summary.segmentIndexAt(5.seconds))
    }

    @Test
    fun `given position in second cue when finding segment then second index is returned`() {
        val summary = ramp.summary()

        val index = summary.segmentIndexAt(15.seconds)

        assertEquals(1, index)
    }

    @Test
    fun `given position past the end when computing progress then it wraps around`() {
        val summary = ramp.summary()

        val fraction = summary.progressFractionAt(50.seconds)

        assertEquals(0.25f, fraction)
    }
}
