package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PlaybackPathTest {
    private fun clickTrack(vararg vamps: Int, loop: Boolean = false) = ClickTrack(
        name = "Track",
        cues = List(4) {
            Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(it + 1), isVamp = it in vamps)
        },
        loop = loop,
    )

    private fun PlaybackPath.places(count: Int = 4) =
        segments.take(count).map { Triple(it.range.start.inWholeSeconds, it.range.endExclusive.inWholeSeconds, it.heldCueIndex) }.toList()

    private fun PlaybackPath.beats(count: Int): List<Duration> = events.map {
        it.duration
    }.filter { it > Duration.ZERO }.take(count).toList()

    @Test
    fun `given no vamps when playing once then there is one segment`() {
        val path = clickTrack().playbackPath(startingAt = 1.seconds, section = null)

        assertEquals(listOf(Triple(0L, 10L, null)), path.places())
        assertEquals(9, path.beats(count = 100).size)
    }

    @Test
    fun `given vamp ahead when playing then everything until its end plays once and then only the vamp`() {
        val path = clickTrack(1).playbackPath(startingAt = Duration.ZERO, section = null)

        assertEquals(listOf(Triple(0L, 3L, 1), Triple(1L, 3L, 1), Triple(1L, 3L, 1)), path.places(count = 3))
        assertEquals(50, path.beats(count = 50).size)
    }

    @Test
    fun `given two vamps when the first one is released then the second one is held`() {
        val path = clickTrack(1, 2).playbackPath(startingAt = 2.seconds, section = null, releasedCueIndex = 1)

        assertEquals(listOf(Triple(0L, 6L, 2), Triple(3L, 6L, 2)), path.places(count = 2))
    }

    @Test
    fun `given looped track when its only vamp is released then it is held again after the loop`() {
        val path = clickTrack(1, loop = true).playbackPath(startingAt = 2.seconds, section = null, releasedCueIndex = 1)

        assertEquals(listOf(Triple(0L, 10L, null), Triple(0L, 3L, 1), Triple(1L, 3L, 1)), path.places(count = 3))
    }

    @Test
    fun `given track passed its vamp when playing once then it plays to the end`() {
        val path = clickTrack(1).playbackPath(startingAt = 4.seconds, section = null)

        assertEquals(listOf(Triple(0L, 10L, null)), path.places())
    }

    @Test
    fun `given section when it has a vamp then vamps outside are ignored`() {
        val path = clickTrack(0, 2).playbackPath(startingAt = 1.seconds, section = CueSection(1, 3))

        assertEquals(listOf(Triple(1L, 6L, 2), Triple(3L, 6L, 2)), path.places(count = 2))
    }

    @Test
    fun `given section of one vamp when playing then it repeats without being held`() {
        val path = clickTrack(1).playbackPath(startingAt = 1.seconds, section = CueSection(1, 1))

        assertEquals(listOf(Triple(1L, 3L, null), Triple(1L, 3L, null)), path.places(count = 2))
    }

    @Test
    fun `given vamp when exporting then it plays once`() {
        val events = clickTrack(1).toPlayerEvents()

        assertEquals(10, events.count())
    }

    @Test
    fun `given vamp with gradual tempo when it repeats then every repetition starts at its first tempo`() {
        val steady = clickTrack(1)
        val track = steady.copy(cues = steady.cues.map { if (it.isVamp) it.copy(endBpm = 120.bpm) else it })

        val path = track.playbackPath(startingAt = Duration.ZERO, section = null)

        val beats = path.beats(count = 5).drop(1)
        assertTrue(beats[0] > beats[1])
        assertEquals(beats.take(2), beats.drop(2))
        val repetition = path.segments.elementAt(1).range
        assertTrue((beats[0] + beats[1] - (repetition.endExclusive - repetition.start)).absoluteValue < 1.milliseconds)
    }

    @Test
    fun `given count in when playing from inside it then the rest of it precedes the track`() {
        val countIn = List(4) { PlayerEvent(2.seconds, ClickSoundType.STRONG) }

        val path = clickTrack(1).playbackPath(startingAt = (-4).seconds, section = null, countIn = countIn)

        assertEquals(listOf(2.seconds, 2.seconds, 1.seconds), path.beats(count = 3))
    }
}
