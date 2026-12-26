package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.Serializable

@Serializable
data class CueSection(val first: Int, val last: Int) {
    val indices: IntRange get() = first..last
}

fun ClickTrack.fitted(section: CueSection?): CueSection? {
    if (section == null || section.first > cues.lastIndex) return null
    val fitted = section.copy(last = minOf(section.last, cues.lastIndex))
    return fitted.takeIf { !rangeOf(it).isEmpty() }
}

fun ClickTrack.rangeOf(section: CueSection?): OpenEndRange<Duration> =
    if (section == null) Duration.ZERO..<durationInTime else startOfCue(section.first)..<startOfCue(section.last + 1)

fun ClickTrack.nearestPositionIn(section: CueSection?, position: Duration): Duration {
    if (section == null) return position
    val range = rangeOf(section)
    return position.coerceAtMost(range.lastPosition).coerceAtLeast(range.start)
}

val OpenEndRange<Duration>.lastPosition: Duration get() = endExclusive - LAST_POSITION_MARGIN

class CueSectionPicker(val section: CueSection, val isPickingLast: Boolean = false) {
    fun pick(index: Int): CueSectionPicker = if (isPickingLast) {
        CueSectionPicker(CueSection(minOf(section.first, index), maxOf(section.first, index)))
    } else {
        CueSectionPicker(CueSection(index, index), isPickingLast = true)
    }
}

private val LAST_POSITION_MARGIN = 1.milliseconds
