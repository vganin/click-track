package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.list.ClickTrackSummary
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.utils.time.rem
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class CuePosition(
    val cueIndex: Int,
    val bar: Int,
    val barCount: Int,
    val beat: Int?,
    val elapsedSeconds: Long,
    val secondsLeftInCue: Long,
)

fun ClickTrackSummary.cuePositionAt(position: Duration?): CuePosition? {
    if (segments.isEmpty()) return null
    val looped = looped(position ?: Duration.ZERO)
    val cueIndex = segmentIndexAt(looped) ?: 0
    val segment = segments[cueIndex]
    val positionInCue = (looped - segment.start).coerceIn(Duration.ZERO, segment.duration)
    val beatsPerBar = segment.timeSignature.noteCount
    val beatInterval = segment.bpm.interval
    val barDuration = beatInterval * beatsPerBar
    val barCount = if (barDuration > Duration.ZERO) ceil(segment.duration / barDuration).toInt().coerceAtLeast(1) else 1
    val beatsElapsed = if (beatInterval > Duration.ZERO) floor(positionInCue / beatInterval).toInt() else 0
    return CuePosition(
        cueIndex = cueIndex,
        bar = if (beatsPerBar > 0) (beatsElapsed / beatsPerBar + 1).coerceAtMost(barCount) else 1,
        barCount = barCount,
        beat = if (position != null && beatsPerBar > 0) beatsElapsed % beatsPerBar else null,
        elapsedSeconds = looped.inWholeSeconds,
        secondsLeftInCue = (segment.duration - positionInCue).inWholeSeconds,
    )
}

fun ClickTrackSummary.cueFractionAt(position: Duration): Float {
    val segment = segmentIndexAt(position)?.let(segments::get) ?: return 0f
    if (segment.duration <= Duration.ZERO) return 0f
    return ((looped(position) - segment.start) / segment.duration).toFloat().coerceIn(0f, 1f)
}

fun ClickTrackSummary.previousCueStart(position: Duration): Duration {
    val looped = looped(position)
    val cueIndex = segmentIndexAt(looped) ?: return Duration.ZERO
    val cueStart = segments[cueIndex].start
    return if (cueIndex == 0 || looped - cueStart > RESTART_CUE_THRESHOLD) cueStart else segments[cueIndex - 1].start
}

fun ClickTrackSummary.nextCueStart(position: Duration): Duration? {
    val cueIndex = segmentIndexAt(looped(position)) ?: return null
    return segments.getOrNull(cueIndex + 1)?.start
}

fun ClickTrackSummary.fractionOf(position: Duration): Double {
    if (duration <= Duration.ZERO) return 0.0
    return (position / duration).coerceIn(0.0, 1.0)
}

private fun ClickTrackSummary.looped(position: Duration): Duration = if (duration > Duration.ZERO) position % duration else Duration.ZERO

private val RESTART_CUE_THRESHOLD = 2.seconds
