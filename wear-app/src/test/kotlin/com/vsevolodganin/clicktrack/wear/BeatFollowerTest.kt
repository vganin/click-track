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
    private val grid = BeatGrid(barDuration, List(BEAT_COUNT) { interval * it })
    private lateinit var start: PlayableProgressTimeMark
    private val beats = CopyOnWriteArrayList<Pair<Int, Duration>>()
    private val follower = BeatFollower { beatIndex, _ -> beats += beatIndex to start.elapsedNow() }

    @BeforeTest
    fun setup() {
        runBlocking(Dispatchers.Default) {
            withTimeoutOrNull(50.milliseconds) { BeatFollower { _, _ -> }.follow(PlayProgress(Duration.ZERO), grid) }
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
        assertEquals(3, grid.nextBeat(position = 590.milliseconds, sinceLastBeat = null))
        assertEquals(3, grid.nextBeat(position = 610.milliseconds, sinceLastBeat = 210.milliseconds))
        assertEquals(4, grid.nextBeat(position = 610.milliseconds, sinceLastBeat = 10.milliseconds))
        assertEquals(4, grid.nextBeat(position = 590.milliseconds, sinceLastBeat = 10.milliseconds))
        assertEquals(4, grid.nextBeat(position = 670.milliseconds, sinceLastBeat = null))
    }

    @Test
    fun `given an uneven rhythm when the next beat is chosen then it follows the uneven grid`() {
        val uneven = BeatGrid(600.milliseconds, listOf(0, 200, 300, 400).map { it.milliseconds })

        assertEquals(2, uneven.nextBeat(position = 200.milliseconds, sinceLastBeat = Duration.ZERO))
        assertEquals(4, uneven.nextBeat(position = 401.milliseconds, sinceLastBeat = 1.milliseconds))
        assertEquals(600.milliseconds, uneven.timeOf(4))
        assertEquals(500.milliseconds, uneven.timeOf(6) - uneven.timeOf(3))
    }

    @Test
    fun `given a rhythm that is not repeated when followed to its end then it returns`() = runBlocking {
        val once = BeatGrid(barDuration, List(BEAT_COUNT) { interval * it }, isRepeated = false)

        val result = withTimeoutOrNull(2.seconds) { follower.follow(PlayProgress(Duration.ZERO, emissionTime = start), once) }

        assertEquals(Unit, result)
        assertEquals(listOf(0, 1, 2, 3), beats.map { it.first })
    }

    @Test
    fun `given an empty bar when followed then it returns`() = runBlocking {
        val result = withTimeoutOrNull(1.seconds) { follower.follow(PlayProgress(Duration.ZERO), BeatGrid(Duration.ZERO, emptyList())) }

        assertEquals(Unit, result)
    }

    private fun followFor(time: Duration, progress: PlayProgress) = runBlocking(Dispatchers.Default) {
        withTimeoutOrNull(time) { follower.follow(progress, grid) }
        Unit
    }

    private companion object {
        const val BEAT_COUNT = 4
    }
}
