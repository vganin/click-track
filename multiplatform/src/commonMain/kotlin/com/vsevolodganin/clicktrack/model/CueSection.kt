package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.Serializable

@Serializable
data class CueSection(val first: Int, val last: Int) {
    val indices: IntRange get() = first..last

    val cueNumbers: String get() = setOf(first + 1, last + 1).joinToString("–")
}

val ClickTrack.repeatedSection: CueSection?
    get() = section
        ?.takeIf { it.first in cues.indices && it.last >= it.first }
        ?.let { it.copy(last = minOf(it.last, cues.lastIndex)) }
        ?.takeIf { !rangeOf(it).isEmpty() }

fun ClickTrack.rangeOf(section: CueSection?): OpenEndRange<Duration> =
    if (section == null) Duration.ZERO..<durationInTime else startOfCue(section.first)..<startOfCue(section.last + 1)

val ClickTrack.isRepeated: Boolean get() = loop || repeatedSection != null

val ClickTrack.playedRange: OpenEndRange<Duration> get() = rangeOf(repeatedSection)

fun ClickTrack.nearestPlayedPosition(position: Duration): Duration {
    val range = rangeOf(repeatedSection ?: return position)
    return position.coerceAtMost(range.lastPosition).coerceAtLeast(range.start)
}

fun CueSection.following(idsBefore: List<String>, idsAfter: List<String>, movedIds: Set<String> = emptySet()): CueSection? {
    val ids = idsBefore.slice(indices).toSet()
    val anchorIds = (ids - movedIds).ifEmpty { ids }
    val anchors = idsAfter.indices.filter { idsAfter[it] in anchorIds }
    if (anchors.isEmpty()) return null
    return CueSection(
        first = (anchors.first() downTo 0).takeWhile { it == anchors.first() || idsAfter[it] in ids }.last(),
        last = (anchors.last()..idsAfter.lastIndex).takeWhile { it == anchors.last() || idsAfter[it] in ids }.last(),
    )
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
