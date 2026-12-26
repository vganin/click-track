package com.vsevolodganin.clicktrack.ui.piece

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class CueStripTest {
    private fun cue(bpm: Int, seconds: Int) = Cue(
        bpm = bpm.bpm,
        timeSignature = TimeSignature(4, 4),
        duration = CueDuration.Time(seconds.seconds),
    )

    private fun clickTrack(vararg cues: Cue, tempoOffset: Int = 0) = ClickTrack(
        name = "",
        cues = cues.toList(),
        loop = false,
        tempoOffset = BeatsPerMinuteOffset(tempoOffset),
    )

    @Test
    fun `given cues of different length when building segments then widths follow time`() {
        val clickTrack = clickTrack(cue(100, seconds = 1), cue(100, seconds = 3))

        val segments = clickTrack.cueStripSegments()

        assertEquals(listOf(0f to 0.25f, 0.25f to 1f), segments.map { it.start to it.end })
    }

    @Test
    fun `given wide tempo range when building segments then slowest and fastest use the whole range`() {
        val clickTrack = clickTrack(cue(60, seconds = 1), cue(160, seconds = 1))

        val segments = clickTrack.cueStripSegments()

        assertEquals(0.4f, segments[0].fillLevel, absoluteTolerance = 0.001f)
        assertEquals(1f, segments[1].fillLevel, absoluteTolerance = 0.001f)
    }

    @Test
    fun `given nearly equal tempos when building segments then heights stay close`() {
        val clickTrack = clickTrack(cue(100, seconds = 1), cue(103, seconds = 1))

        val segments = clickTrack.cueStripSegments()

        assertTrue(segments[1].fillLevel - segments[0].fillLevel < 0.1f)
    }

    @Test
    fun `given cue with end tempo when building segments then its height goes to the end tempo`() {
        val clickTrack = clickTrack(cue(60, seconds = 1), cue(60, seconds = 1).copy(endBpm = 160.bpm))

        val segments = clickTrack.cueStripSegments()

        assertEquals(0.4f, segments[0].endFillLevel, absoluteTolerance = 0.001f)
        assertEquals(0.4f, segments[1].fillLevel, absoluteTolerance = 0.001f)
        assertEquals(1f, segments[1].endFillLevel, absoluteTolerance = 0.001f)
    }

    @Test
    fun `given large negative tempo offset when building segments then tempo stays valid`() {
        val clickTrack = clickTrack(cue(10, seconds = 1), tempoOffset = -20)

        val segments = clickTrack.cueStripSegments()

        assertEquals(1, segments.size)
    }

    @Test
    fun `given click track without cues when building segments then there are none`() {
        val clickTrack = clickTrack()

        val segments = clickTrack.cueStripSegments()

        assertEquals(emptyList(), segments)
    }
}
