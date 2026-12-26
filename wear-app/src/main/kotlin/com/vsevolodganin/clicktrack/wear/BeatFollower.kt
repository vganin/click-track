package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.PlayProgress
import kotlin.math.floor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

class BeatFollower(private val onBeat: (beatIndex: Int, interval: Duration) -> Unit) {
    private var lastBeat: TimeMark? = null

    suspend fun follow(progress: PlayProgress, grid: BeatGrid) {
        if (grid.isEmpty) return
        val start = progress.awaitStart()
        var beat = grid.nextBeat(start.elapsedNow(), lastBeat?.elapsedNow())
        while (grid.has(beat)) {
            delay(grid.timeOf(beat) - start.elapsedNow())
            lastBeat = TimeSource.Monotonic.markNow()
            onBeat(grid.indexOf(beat), grid.timeOf(beat + 1) - grid.timeOf(beat))
            beat = grid.nextBeat(start.elapsedNow(), Duration.ZERO)
        }
    }

    private suspend fun PlayProgress.awaitStart(): TimeMark {
        val initialPosition = realPosition
        var position = realPosition
        while (position <= initialPosition) {
            delay(START_CHECK_INTERVAL)
            position = realPosition
        }
        return TimeSource.Monotonic.markNow() - position
    }

    private companion object {
        val START_CHECK_INTERVAL = 2.milliseconds
    }
}

class BeatGrid(private val duration: Duration, private val times: List<Duration>, private val isRepeated: Boolean = true) {
    val isEmpty: Boolean get() = times.isEmpty() || !duration.isPositive()

    fun has(beat: Long): Boolean = isRepeated || beat < times.size

    fun indexOf(beat: Long): Int = beat.mod(times.size)

    fun timeOf(beat: Long): Duration = duration * beat.floorDiv(times.size).toDouble() + times[indexOf(beat)]

    fun nextBeat(position: Duration, sinceLastBeat: Duration?): Long {
        val bar = floor(position / duration)
        val following = times.binarySearch(position - duration * bar).let { if (it >= 0) it else -it - 1 }
        val candidate = bar.toLong() * times.size + following
        val nearest = (candidate - 1..candidate + 1).minBy { (timeOf(it) - position).absoluteValue }
        val interval = minOf(timeOf(nearest) - timeOf(nearest - 1), timeOf(nearest + 1) - timeOf(nearest))
        val isAlreadyHeard = sinceLastBeat != null && sinceLastBeat < interval / 4
        val isMissed = position - timeOf(nearest) > minOf(MAX_DELAY, interval / 4)
        return if (isAlreadyHeard || isMissed) nearest + 1 else nearest
    }

    private companion object {
        val MAX_DELAY = 60.milliseconds
    }
}
