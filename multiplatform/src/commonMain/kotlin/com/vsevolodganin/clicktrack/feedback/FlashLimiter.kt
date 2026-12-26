package com.vsevolodganin.clicktrack.feedback

import kotlin.math.round
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class FlashLimiter(private val timeSource: TimeSource = TimeSource.Monotonic) {
    private class Flash(val beat: Beat, val timeline: BeatTimeline, val shownAt: TimeMark)

    private var lastFlash: Flash? = null

    fun tryFlash(beat: Beat, timeline: BeatTimeline): Boolean {
        if (!beat.isStrong && timeline.hasStrongBeatSoonAfter(beat)) return false
        if (lastFlash?.let { it.timeUntil(beat, timeline) < MIN_FLASH_INTERVAL } == true) return false
        lastFlash = Flash(beat, timeline, timeSource.markNow())
        return true
    }

    private fun BeatTimeline.hasStrongBeatSoonAfter(beat: Beat): Boolean = beatsFrom(beat.at)
        .takeWhile { it.at - beat.at < MIN_FLASH_INTERVAL }
        .any { it.isStrong }

    private fun Flash.timeUntil(nextBeat: Beat, nextTimeline: BeatTimeline): Duration {
        val measured = shownAt.elapsedNow()
        if (timeline !== nextTimeline) return measured
        val distance = nextBeat.at - beat.at
        val exact = distance + timeline.duration * round((measured - distance) / timeline.duration)
        return if ((exact - measured).absoluteValue < MAX_JITTER) exact else measured
    }

    private companion object {
        val MIN_FLASH_INTERVAL = 333.milliseconds
        val MAX_JITTER = 30.milliseconds
    }
}
