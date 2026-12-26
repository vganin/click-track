package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.PlayProgress
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

class BeatFollower(private val onBeat: (beatIndex: Int, interval: Duration) -> Unit) {
    private var lastBeat: TimeMark? = null

    suspend fun follow(progress: PlayProgress, barDuration: Duration, beatCount: Int) {
        if (beatCount <= 0 || !barDuration.isPositive()) return
        val interval = barDuration / beatCount
        val start = progress.awaitStart()
        var beat = nextBeat(start.elapsedNow(), interval, lastBeat?.elapsedNow())
        while (true) {
            delay(interval * beat.toDouble() - start.elapsedNow())
            lastBeat = TimeSource.Monotonic.markNow()
            onBeat(beat.mod(beatCount), interval)
            beat = nextBeat(start.elapsedNow(), interval, Duration.ZERO)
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

private val MAX_DELAY = 60.milliseconds

internal fun nextBeat(position: Duration, interval: Duration, sinceLastBeat: Duration?): Long {
    val nearest = (position / interval).roundToLong()
    val isAlreadyHeard = sinceLastBeat != null && sinceLastBeat < interval / 4
    val isMissed = position - interval * nearest.toDouble() > minOf(MAX_DELAY, interval / 4)
    return if (isAlreadyHeard || isMissed) nearest + 1 else nearest
}
