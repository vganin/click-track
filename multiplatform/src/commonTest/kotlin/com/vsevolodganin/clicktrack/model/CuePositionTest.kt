package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class CuePositionTest {
    private fun clickTrack(vararg beats: Int) = ClickTrack(
        name = "",
        cues = beats.map { Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(it)) },
        loop = false,
    )

    @Test
    fun `given position inside second cue when locating then it is that cue`() {
        val clickTrack = clickTrack(4, 8)

        val position = clickTrack.cueAt(6.seconds)

        assertEquals(CuePosition(index = 1, start = 4.seconds, elapsed = 2.seconds, duration = 8.seconds), position)
    }

    @Test
    fun `given position on cue boundary when locating then it is the next cue`() {
        val clickTrack = clickTrack(4, 8)

        val position = clickTrack.cueAt(4.seconds)

        assertEquals(CuePosition(index = 1, start = 4.seconds, elapsed = 0.seconds, duration = 8.seconds), position)
    }

    @Test
    fun `given position past the end when locating then it is the end of last cue`() {
        val clickTrack = clickTrack(4, 8)

        val position = clickTrack.cueAt(20.seconds)

        assertEquals(CuePosition(index = 1, start = 4.seconds, elapsed = 8.seconds, duration = 8.seconds), position)
    }

    @Test
    fun `given click track without cues when locating then there is no cue`() {
        val clickTrack = clickTrack()

        val position = clickTrack.cueAt(1.seconds)

        assertEquals(null, position)
    }

    @Test
    fun `given position in second bar when counting bars then partial last bar counts`() {
        val clickTrack = clickTrack(10)

        val bars = clickTrack.barsAt(clickTrack.cueAt(5.seconds)!!)

        assertEquals(listOf(2, 3, 2), listOf(bars.current, bars.count, bars.left))
    }

    @Test
    fun `given bar boundary when counting bars then it is the next bar`() {
        val clickTrack = clickTrack(8)

        val bars = clickTrack.barsAt(clickTrack.cueAt(4.seconds)!!)

        assertEquals(listOf(2, 2, 1), listOf(bars.current, bars.count, bars.left))
    }

    @Test
    fun `given last cue when looking for next then only a looped click track has one`() {
        val clickTrack = clickTrack(4, 8)

        val next = listOf(clickTrack, clickTrack.copy(loop = true)).map { it.nextCueIndex(1) }

        assertEquals(listOf(null, 0), next)
    }

    @Test
    fun `given section when going to next cue then it stays inside the section`() {
        val clickTrack = clickTrack(4, 4, 4).copy(section = CueSection(0, 1))

        val next = listOf(0, 1).map(clickTrack::nextCueIndex)

        assertEquals(listOf<Int?>(1, 0), next)
    }

    @Test
    fun `given start of section when going to previous cue then it stays there`() {
        val clickTrack = clickTrack(10, 10, 10).copy(section = CueSection(1, 2))
        val position = CuePosition(index = 1, start = 10.seconds, elapsed = 0.seconds, duration = 10.seconds)

        val previous = clickTrack.previousCueIndex(position)

        assertEquals(1, previous)
    }
}
