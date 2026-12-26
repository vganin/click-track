package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeMark
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeSource
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.abs
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class BeatFollowerTest {
    private val interval = 200.milliseconds
    private val barDuration = interval * BEAT_COUNT
    private lateinit var start: PlayableProgressTimeMark
    private val beats = CopyOnWriteArrayList<Pair<Int, Duration>>()
    private val follower = BeatFollower { beatIndex, _ -> beats += beatIndex to start.elapsedNow() }

    @BeforeTest
    fun setup() {
        runBlocking(Dispatchers.Default) {
            withTimeoutOrNull(50.milliseconds) { BeatFollower { _, _ -> }.follow(PlayProgress(Duration.ZERO), barDuration, BEAT_COUNT) }
        }
        start = PlayableProgressTimeSource.markNow()
    }

    @Test
    fun `given playback from the start when followed then each beat is reported on time`() {
        followFor(1100.milliseconds, PlayProgress(Duration.ZERO, emissionTime = start))

        assertEquals(listOf(0, 1, 2, 3, 0, 1), beats.map { it.first })
        beats.forEachIndexed { index, (_, time) ->
            assertTrue(abs((time - interval * index).inWholeMilliseconds) < 100, "Beat $index was at $time")
        }
    }

    @Test
    fun `given sound that is not heard yet when followed then the first beat waits for it`() {
        followFor(500.milliseconds, PlayProgress(position = (-300).milliseconds, notBefore = Duration.ZERO, emissionTime = start))

        assertEquals(0, beats.first().first)
        assertTrue(beats.first().second >= 300.milliseconds, "First beat was at ${beats.first().second}")
    }

    @Test
    fun `given a repeated progress right after a beat when followed then the beat is not repeated`() {
        followFor(230.milliseconds, PlayProgress(Duration.ZERO, emissionTime = start))
        followFor(200.milliseconds, PlayProgress((-20).milliseconds, emissionTime = start))

        assertEquals(listOf(0, 1, 2), beats.map { it.first })
    }

    @Test
    fun `given a position in the middle of the bar when followed then it continues with the next beat`() {
        followFor(250.milliseconds, PlayProgress(position = 300.milliseconds, emissionTime = start))

        assertEquals(2, beats.first().first)
    }

    @Test
    fun `given positions around a beat when the next beat is chosen then none is doubled or lost`() {
        assertEquals(3, nextBeat(position = 590.milliseconds, interval = interval, sinceLastBeat = null))
        assertEquals(3, nextBeat(position = 610.milliseconds, interval = interval, sinceLastBeat = 210.milliseconds))
        assertEquals(4, nextBeat(position = 610.milliseconds, interval = interval, sinceLastBeat = 10.milliseconds))
        assertEquals(4, nextBeat(position = 590.milliseconds, interval = interval, sinceLastBeat = 10.milliseconds))
        assertEquals(4, nextBeat(position = 670.milliseconds, interval = interval, sinceLastBeat = null))
    }

    @Test
    fun `given an empty bar when followed then it returns`() = runBlocking {
        val result = withTimeoutOrNull(1.seconds) { follower.follow(PlayProgress(Duration.ZERO), Duration.ZERO, beatCount = 0) }

        assertEquals(Unit, result)
    }

    private fun followFor(time: Duration, progress: PlayProgress) = runBlocking(Dispatchers.Default) {
        withTimeoutOrNull(time) { follower.follow(progress, barDuration, BEAT_COUNT) }
        Unit
    }

    private companion object {
        const val BEAT_COUNT = 4
    }
}
