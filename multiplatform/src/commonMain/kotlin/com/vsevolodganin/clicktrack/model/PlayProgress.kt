package com.vsevolodganin.clicktrack.model

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlin.time.ExperimentalTime
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlin.time.toDuration
import kotlinx.serialization.Serializable

@Serializable
data class PlayProgress(
    private val position: Duration,
    val isPaused: Boolean = false,
    private val notBefore: Duration? = null,
    private val notAfter: Duration? = null,
    private val speed: Double = 1.0,
    private val emissionTime: PlayableProgressTimeMark = PlayableProgressTimeSource.markNow(),
) {
    val realPosition: Duration
        get() {
            if (isPaused) return position
            val runningPosition = position + emissionTime.elapsedNow() * speed
            return runningPosition
                .coerceAtMost(notAfter ?: Duration.INFINITE)
                .coerceAtLeast(notBefore ?: -Duration.INFINITE)
        }

    fun timeUntil(target: Duration): Duration? {
        if (isPaused || (notBefore != null && target < notBefore - POSITION_TOLERANCE)) return null
        if (notAfter != null && target > notAfter) return Duration.INFINITE
        return (target - position) / speed - emissionTime.elapsedNow()
    }

    fun since(start: Duration): PlayProgress = copy(
        position = position - start,
        notBefore = notBefore?.minus(start),
        notAfter = notAfter?.minus(start),
    )

    fun stretched(factor: Double): PlayProgress =
        copy(
            position = position * factor,
            notBefore = notBefore?.times(factor),
            notAfter = notAfter?.times(factor),
            speed = speed * factor,
        )
}

private val POSITION_TOLERANCE = 1.milliseconds

@Serializable
data class PlayableProgressTimeMark(private val startedAtMillis: Long) : TimeMark {
    override fun elapsedNow(): Duration {
        return (elapsedRealtimeNanos() - startedAtMillis).toDuration(DurationUnit.NANOSECONDS)
    }

    override fun plus(duration: Duration): PlayableProgressTimeMark {
        return PlayableProgressTimeMark(startedAtMillis + duration.inWholeNanoseconds)
    }

    override fun minus(duration: Duration): TimeMark {
        return PlayableProgressTimeMark(startedAtMillis - duration.inWholeNanoseconds)
    }
}

object PlayableProgressTimeSource : TimeSource {
    override fun markNow(): PlayableProgressTimeMark {
        return PlayableProgressTimeMark(elapsedRealtimeNanos())
    }
}

@OptIn(ExperimentalTime::class)
private fun elapsedRealtimeNanos(): Long = Clock.System.now().run { epochSeconds * 1_000_000_000L + nanosecondsOfSecond }
