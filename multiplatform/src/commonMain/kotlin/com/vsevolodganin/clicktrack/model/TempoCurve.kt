package com.vsevolodganin.clicktrack.model

import kotlin.math.roundToInt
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

    fun tempoAt(elapsed: Duration): BeatsPerMinute = when {
        isConstant || elapsed <= Duration.ZERO -> start
        elapsed >= duration -> end
        else -> (start.value + (end.value - start.value) * (elapsed / duration)).roundToInt().bpm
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

fun constantTempo(bpm: BeatsPerMinute) = TempoCurve(start = bpm, end = bpm, duration = Duration.ZERO)

const val TEMPO_ARROW = "→"

fun Cue.tempoText(offset: BeatsPerMinuteOffset): String {
    val start = bpm + offset
    val end = (endBpm ?: bpm) + offset
    return if (start == end) "${start.value}" else "${start.value} $TEMPO_ARROW ${end.value}"
}

fun ClickTrack.tempoRange(): IntRange {
    val tempos = cues.flatMap { listOf(it.bpm, it.endBpm ?: it.bpm) }.map { (it + tempoOffset).value }
    return (tempos.minOrNull() ?: 0)..(tempos.maxOrNull() ?: 0)
}

internal fun averageBeatInterval(start: BeatsPerMinute, end: BeatsPerMinute): Duration = 2.minutes / (start.value + end.value)
