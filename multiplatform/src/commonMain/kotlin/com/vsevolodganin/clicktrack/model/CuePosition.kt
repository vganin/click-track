package com.vsevolodganin.clicktrack.model

import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class CuePosition(
    val index: Int,
    val start: Duration,
    val elapsed: Duration,
    val duration: Duration,
)

fun ClickTrack.startOfCue(index: Int): Duration {
    return cues.take(index).fold(Duration.ZERO) { start, cue -> start + cue.durationAsTimeWithBpmOffset(tempoOffset) }
}

fun ClickTrack.cueAt(position: Duration): CuePosition? {
    var start = Duration.ZERO
    cues.forEachIndexed { index, cue ->
        val duration = cue.durationAsTimeWithBpmOffset(tempoOffset)
        if (position < start + duration || index == cues.lastIndex) {
            return CuePosition(
                index = index,
                start = start,
                elapsed = (position - start).coerceIn(Duration.ZERO, duration),
                duration = duration,
            )
        }
        start += duration
    }
    return null
}

fun ClickTrack.nextCueIndex(index: Int, section: CueSection? = null): Int? = when {
    section != null -> if (index in section.first..<section.last) index + 1 else section.first
    index < cues.lastIndex -> index + 1
    loop -> 0
    else -> null
}

fun CuePosition.previousCueIndex(section: CueSection? = null): Int {
    val firstIndex = section?.first ?: 0
    return if (elapsed <= PREVIOUS_CUE_THRESHOLD && index > firstIndex) index - 1 else index
}

data class CueBars(val position: Double, val count: Int) {
    val current: Int get() = (position + ROUNDING_TOLERANCE).toInt().coerceIn(0, count - 1) + 1
    val left: Int get() = count - current + 1
}

fun ClickTrack.barsAt(position: CuePosition): CueBars {
    val cue = cues[position.index]
    val tempoCurve = cue.tempoCurve(tempoOffset)
    return CueBars(
        position = tempoCurve.beatsAt(position.elapsed) / cue.beatsPerBar,
        count = ceil(tempoCurve.beatsAt(position.duration) / cue.beatsPerBar - ROUNDING_TOLERANCE).toInt().coerceAtLeast(1),
    )
}

fun ClickTrack.tempoAt(position: CuePosition): BeatsPerMinute =
    cues[position.index].tempoCurve(tempoOffset).tempoAt(position.elapsed)

fun ClickTrack.startOfBar(cueIndex: Int, bar: Int): Duration {
    val cue = cues[cueIndex]
    return startOfCue(cueIndex) + cue.tempoCurve(tempoOffset).timeAt((bar * cue.beatsPerBar).toDouble())
}

private val Cue.beatsPerBar: Int get() = timeSignature.noteCount.coerceAtLeast(1)

private val PREVIOUS_CUE_THRESHOLD = 1.5.seconds
private const val ROUNDING_TOLERANCE = 1e-6
