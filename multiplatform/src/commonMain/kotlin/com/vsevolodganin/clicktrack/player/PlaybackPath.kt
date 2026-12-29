package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.rangeOf
import com.vsevolodganin.clicktrack.primitiveaudio.PlaybackSegment
import kotlin.time.Duration

val List<PlayerEvent>.duration: Duration get() = fold(Duration.ZERO) { total, event -> total + event.duration }

class PlaybackPath(val segments: Sequence<PlaybackSegment>, val events: Sequence<PlayerEvent>)

fun ClickTrack.playbackPath(
    startingAt: Duration,
    section: CueSection?,
    releasedCueIndex: Int? = null,
    countIn: List<PlayerEvent> = emptyList(),
): PlaybackPath {
    val played = section ?: CueSection(0, cues.lastIndex)
    val isLooped = loop || section != null
    val parts = parts(played, isLooped, cueAt(startingAt)?.index ?: 0, releasedCueIndex)
    val events = parts.flatMap { part -> part.events() }
    return PlaybackPath(
        segments = parts.map(Part::segment),
        events = if (startingAt.isNegative()) {
            (countIn.asSequence() + events).startingAt(countIn.duration + startingAt)
        } else {
            events.startingAt(startingAt - rangeOf(played).start)
        },
    )
}

private class Part(val events: () -> Sequence<PlayerEvent>, val segment: PlaybackSegment)

private fun ClickTrack.part(section: CueSection, heldCueIndex: Int? = null) = Part(
    events = { copy(cues = cues.slice(section.indices)).toPlayerEvents() },
    segment = PlaybackSegment(rangeOf(section), heldCueIndex),
)

private fun ClickTrack.parts(played: CueSection, isLooped: Boolean, currentCueIndex: Int, releasedCueIndex: Int?): Sequence<Part> {
    val vamps = vampsIn(played, isLooped)
    val vampAhead = vamps.firstOrNull { it > currentCueIndex || (it == currentCueIndex && it != releasedCueIndex) }
    val vampAfterLoop = vamps.firstOrNull().takeIf { isLooped }
    val whole = part(played)
    return when {
        vampAhead != null -> held(played, vampAhead)
        vampAfterLoop != null -> sequenceOf(whole) + held(played, vampAfterLoop)
        isLooped -> sequence { while (true) yield(whole) }
        else -> sequenceOf(whole)
    }
}

private fun ClickTrack.vampsIn(played: CueSection, isLooped: Boolean): List<Int> {
    val isOnlyCue = played.first == played.last
    if (isLooped && isOnlyCue) return emptyList()
    return played.indices.filter { cues[it].isVamp && !rangeOf(CueSection(it, it)).isEmpty() }
}

private fun ClickTrack.held(played: CueSection, vamp: Int): Sequence<Part> {
    val untilVampEnd = part(CueSection(played.first, vamp), heldCueIndex = vamp)
    val repetition = part(CueSection(vamp, vamp), heldCueIndex = vamp)
    return sequence {
        yield(untilVampEnd)
        while (true) yield(repetition)
    }
}
