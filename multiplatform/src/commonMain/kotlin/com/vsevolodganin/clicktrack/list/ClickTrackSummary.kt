package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.ui.piece.TempoMapSegment
import com.vsevolodganin.clicktrack.utils.time.rem
import kotlin.time.Duration

data class ClickTrackSummary(
    val duration: Duration,
    val minBpm: BeatsPerMinute?,
    val maxBpm: BeatsPerMinute?,
    val timeSignature: TimeSignature?,
    val segments: List<TempoSegment>,
) {
    val cueCount: Int get() = segments.size
    val hasMixedTimeSignatures: Boolean get() = timeSignature == null && segments.isNotEmpty()
    val tempoMapSegments: List<TempoMapSegment> get() = segments.map { TempoMapSegment(it.duration, it.bpm) }

    fun segmentIndexAt(position: Duration): Int? {
        if (segments.isEmpty()) return null
        val looped = if (duration > Duration.ZERO) position % duration else Duration.ZERO
        return segments.indexOfLast { it.start <= looped }.coerceAtLeast(0)
    }

    fun progressFractionAt(position: Duration): Float {
        if (duration <= Duration.ZERO) return 0f
        return ((position % duration) / duration).toFloat().coerceIn(0f, 1f)
    }
}

data class TempoSegment(
    val start: Duration,
    val duration: Duration,
    val bpm: BeatsPerMinute,
    val timeSignature: TimeSignature,
)

fun ClickTrack.summary(): ClickTrackSummary {
    var start = Duration.ZERO
    val segments = cues.map { cue ->
        val duration = cue.durationAsTimeWithBpmOffset(tempoOffset)
        TempoSegment(
            start = start,
            duration = duration,
            bpm = cue.bpm + tempoOffset,
            timeSignature = cue.timeSignature,
        ).also { start += duration }
    }
    return ClickTrackSummary(
        duration = start,
        minBpm = segments.minOfOrNull { it.bpm },
        maxBpm = segments.maxOfOrNull { it.bpm },
        timeSignature = segments.map { it.timeSignature }.distinct().singleOrNull(),
        segments = segments,
    )
}
