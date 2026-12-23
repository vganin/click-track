package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration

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
