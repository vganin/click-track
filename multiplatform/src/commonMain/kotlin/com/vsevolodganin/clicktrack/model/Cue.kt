package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class Cue(
    val name: String? = null,
    val bpm: BeatsPerMinute,
    val timeSignature: TimeSignature,
    @Serializable(CueDurationWithOldNamesSerializer::class)
    val duration: CueDuration,
    val pattern: NotePattern = NotePattern.STRAIGHT_X1,
    val accents: List<BeatAccent>? = null,
    val endBpm: BeatsPerMinute? = null,
    val isVamp: Boolean = false,
) {
    val finalBpm: BeatsPerMinute get() = endBpm ?: bpm

    fun durationAsTimeWithBpmOffset(offset: BeatsPerMinuteOffset): Duration {
        return duration.asTimeGiven(averageBeatIntervalWithBpmOffset(offset), timeSignature)
    }

    fun averageBeatIntervalWithBpmOffset(offset: BeatsPerMinuteOffset): Duration {
        return averageBeatInterval(bpm + offset, finalBpm + offset)
    }

    fun tempoCurve(offset: BeatsPerMinuteOffset) = TempoCurve(
        start = bpm + offset,
        end = finalBpm + offset,
        duration = durationAsTimeWithBpmOffset(offset),
    )
}
