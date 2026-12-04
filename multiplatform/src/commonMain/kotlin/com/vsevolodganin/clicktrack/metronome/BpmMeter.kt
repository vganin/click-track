package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import dev.zacsweers.metro.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime

@Inject
class BpmMeter {
    private val samples: Array<Long?> = Array(HISTORY_SIZE) { null }
    private var index: Int = 0

    fun addTap() {
        val now = now()
        samples[index] = now
        index = (index + 1) % HISTORY_SIZE
    }

    fun calculateBpm(): BeatsPerMinute? {
        val now = now()
        val applicableSamples = samples
            .asSequence()
            .filterNotNull()
            .filter { now - it < BPM_METER_TIME_WINDOW_MILLIS }
            .toList()
            .takeIf { it.size >= BPM_METER_MIN_TAP_COUNT }
            ?: return null
        val minTime = applicableSamples.minOrNull() ?: return null
        val maxTime = applicableSamples.maxOrNull() ?: return null
        return BeatsPerMinute(
            beatCount = applicableSamples.size - 1,
            timelapse = (maxTime - minTime).milliseconds,
        )
    }

    @OptIn(ExperimentalTime::class)
    private fun now() = Clock.System.now().toEpochMilliseconds()
}

const val BPM_METER_TIME_WINDOW_MILLIS = 3000L
const val BPM_METER_MIN_TAP_COUNT = 3
private const val HISTORY_SIZE = 10
