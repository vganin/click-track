package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.metronome.metronomeClickTrack
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class FlashLimiterTest {
    private fun flashes(bpm: BeatsPerMinute, beatsPerBar: Int, count: Int, jitter: Duration = Duration.ZERO): List<Boolean> {
        val timeSource = TestTimeSource()
        val limiter = FlashLimiter(timeSource)
        val timeline = metronomeClickTrack("", bpm, NotePattern.STRAIGHT_X1, TimeSignature(beatsPerBar, 4), emptyList()).beatTimeline()
        var previous = Duration.ZERO
        return timeline.beatsFrom(Duration.ZERO).take(count).toList().mapIndexed { index, beat ->
            val shownAt = beat.at + if (index % 2 == 0) jitter else Duration.ZERO
            timeSource += shownAt - previous
            previous = shownAt
            limiter.tryFlash(beat, timeline)
        }
    }

    @Test
    fun `given three beats a second when timing is uneven then every beat flashes`() {
        val tempo = 180.bpm

        val flashes = flashes(tempo, beatsPerBar = 4, count = 8, jitter = 10.milliseconds)

        assertEquals(List(8) { true }, flashes)
    }

    @Test
    fun `given fast tempo when beats are played then every other one flashes and strong ones always do`() {
        val tempo = 240.bpm

        val flashes = flashes(tempo, beatsPerBar = 4, count = 8)

        assertEquals(listOf(true, false, true, false, true, false, true, false), flashes)
    }

    @Test
    fun `given fast odd bar when beats are played then weak one before the strong one is skipped`() {
        val tempo = 240.bpm

        val flashes = flashes(tempo, beatsPerBar = 3, count = 6)

        assertEquals(listOf(true, false, false, true, false, false), flashes)
    }

    @Test
    fun `given only strong beats when they are too frequent then some are skipped`() {
        val tempo = 240.bpm

        val flashes = flashes(tempo, beatsPerBar = 1, count = 4)

        assertEquals(listOf(true, false, true, false), flashes)
    }
}
