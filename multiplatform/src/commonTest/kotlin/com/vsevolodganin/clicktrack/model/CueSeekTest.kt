package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class CueSeekTest {
    private fun clickTrack(vararg beats: Int) = ClickTrack(
        name = "",
        cues = beats.map { Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(it)) },
        loop = false,
    )

    @Test
    fun `given position close to cue start when dragging then it snaps from both sides`() {
        val clickTrack = clickTrack(40, 40)

        val starts = listOf(2, 20, 38, 40, 42, 44, 79).map { clickTrack.cueStartNear(it.seconds, maxDistance = 3.seconds) }

        assertEquals(listOf(0, null, 1, 1, 1, null, null), starts)
    }

    @Test
    fun `given short cue when dragging through its middle then it does not snap`() {
        val clickTrack = clickTrack(40, 4, 40)

        val start = clickTrack.cueStartNear(position = 42.seconds, maxDistance = 10.seconds)

        assertEquals(null, start)
    }

    @Test
    fun `given partial last bar when taking its start then it is inside the cue`() {
        val clickTrack = clickTrack(4, 10)

        val start = clickTrack.startOfBar(cueIndex = 1, bar = 2)

        assertEquals(12.seconds, start)
        assertEquals(3, clickTrack.barsAt(clickTrack.cueAt(start)!!).current)
    }

    @Test
    fun `given touched place when nothing is turned then it is the bar at that place`() {
        val fractions = listOf(0.0, 0.3, 0.999)

        val bars = fractions.map { BarSelector(barCount = 8, turnFraction = it).bar }

        assertEquals(listOf(0, 2, 7), bars)
    }

    @Test
    fun `given last bar when turning past the end then it stays there and does not wrap`() {
        val selector = BarSelector(barCount = 8, turnFraction = 0.95)

        selector.turnBy(90f)

        assertEquals(7, selector.bar)
    }

    @Test
    fun `given turn past the end when turning back then the bar follows the finger`() {
        val selector = BarSelector(barCount = 8, turnFraction = 0.95)
        selector.turnBy(40f)

        selector.turnBy(-40f - 45f)

        assertEquals(6, selector.bar)
    }

    @Test
    fun `given many bars when turning by a small angle then it moves by one bar`() {
        val selector = BarSelector(barCount = 200, turnFraction = 0.5025)

        selector.turnBy(7.5f)

        assertEquals(101, selector.bar)
    }
}
