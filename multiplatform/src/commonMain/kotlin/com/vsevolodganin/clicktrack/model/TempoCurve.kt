package com.vsevolodganin.clicktrack.model

import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class TempoCurve(val start: BeatsPerMinute, val end: BeatsPerMinute, val duration: Duration) {
    val isConstant: Boolean get() = start == end

    private val totalBeats: Double = duration / averageBeatInterval(start, end)

    fun beatsAt(elapsed: Duration): Double = when {
        isConstant || elapsed <= Duration.ZERO -> elapsed / start.interval
        elapsed >= duration -> totalBeats + (elapsed - duration) / end.interval
        else -> {
            val fraction = elapsed / duration
            val averageTempoSoFar = start.value + (end.value - start.value) * fraction / 2
            totalBeats * fraction * averageTempoSoFar / averageTempo
        }
    }

    fun timeAt(beats: Double): Duration = when {
        isConstant || beats <= 0 -> start.interval * beats
        beats >= totalBeats -> duration + end.interval * (beats - totalBeats)
        else -> {
            val fraction = beats / totalBeats
            val startSquared = start.value.toDouble() * start.value
            val endSquared = end.value.toDouble() * end.value
            val tempo = sqrt(startSquared + (endSquared - startSquared) * fraction)
            duration * (fraction * averageTempo * 2 / (start.value + tempo))
        }
    }

    private val averageTempo: Double get() = (start.value + end.value) / 2.0
}

internal fun averageBeatInterval(start: BeatsPerMinute, end: BeatsPerMinute): Duration = 2.minutes / (start.value + end.value)
