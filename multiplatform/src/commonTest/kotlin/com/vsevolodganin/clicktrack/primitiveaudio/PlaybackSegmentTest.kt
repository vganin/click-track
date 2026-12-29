package com.vsevolodganin.clicktrack.primitiveaudio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class PlaybackSegmentTest {
    private val lead = PlaybackSegment(Duration.ZERO..<4.seconds)
    private val vamp = PlaybackSegment(3.seconds..<4.seconds)
    private val segments = sequenceOf(lead) + vamp.repeated()

    @Test
    fun `given time within the first segment when moving on then the segment stays`() {
        val (position, left) = segments.after(startingAt = 1.seconds, elapsed = 2.seconds)

        assertEquals(3.seconds, position)
        assertEquals(lead, left.first())
    }

    @Test
    fun `given time beyond several segments when moving on then position is in the last one reached`() {
        val (position, left) = segments.after(startingAt = 1.seconds, elapsed = 5.5.seconds)

        assertEquals(3.5.seconds, position)
        assertEquals(vamp, left.first())
    }
}
