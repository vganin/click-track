package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class PlayThroughRestartsTest {
    private class Play(val startingAt: Duration, val events: List<PlayerEvent>)

    private val restarts = Channel<Unit>(Channel.CONFLATED)
    private val plays = mutableListOf<Play>()
    private val beats = List(10) { PlayerEvent(1.seconds, ClickSoundType.WEAK) }

    private fun TestScope.launchPlayback(
        startingAt: Duration = Duration.ZERO,
        isEndless: Boolean = true,
        segment: PlaybackSegment = PlaybackSegment(Duration.ZERO..<10.seconds),
    ) = backgroundScope.launch {
        playThroughRestarts(startingAt, segment.repeated(), beats.asSequence(), restarts, testTimeSource) { position, _, events ->
            plays += Play(position, events.filter { it.duration > Duration.ZERO }.toList())
            if (isEndless) awaitCancellation()
        }
    }

    @Test
    fun `given playback when the engine stops then playback goes on from the same place`() = runTest {
        launchPlayback()
        advanceTimeBy(3.seconds)

        restarts.send(Unit)
        runCurrent()

        assertEquals(listOf(Duration.ZERO, 3.seconds), plays.map(Play::startingAt))
        assertEquals(beats.drop(3), plays.last().events)
    }

    @Test
    fun `given playback restarted once when the engine stops again then the elapsed time adds up`() = runTest {
        launchPlayback()
        advanceTimeBy(3.seconds)
        restarts.send(Unit)
        advanceTimeBy(2.seconds)

        restarts.send(Unit)
        runCurrent()

        assertEquals(5.seconds, plays.last().startingAt)
    }

    @Test
    fun `given playback near the end when the engine stops in the next iteration then the place wraps around`() = runTest {
        launchPlayback(startingAt = 9.seconds)
        advanceTimeBy(3.seconds)

        restarts.send(Unit)
        runCurrent()

        assertEquals(2.seconds, plays.last().startingAt)
    }

    @Test
    fun `given count in longer than the track when the engine stops then the count in goes on`() = runTest {
        launchPlayback(startingAt = (-20).seconds)
        advanceTimeBy(3.seconds)

        restarts.send(Unit)
        runCurrent()

        assertEquals((-17).seconds, plays.last().startingAt)
    }

    @Test
    fun `given no engine stops when playback finishes then it is not repeated`() = runTest {
        val playback = launchPlayback(isEndless = false)

        runCurrent()

        assertTrue(playback.isCompleted)
        assertFalse(playback.isCancelled)
        assertEquals(1, plays.size)
    }

    @Test
    fun `given section near its end when the engine stops in the next iteration then the place wraps to its start`() = runTest {
        launchPlayback(startingAt = 19.seconds, segment = PlaybackSegment(10.seconds..<20.seconds))
        advanceTimeBy(3.seconds)

        restarts.send(Unit)
        runCurrent()

        assertEquals(12.seconds, plays.last().startingAt)
    }
}
