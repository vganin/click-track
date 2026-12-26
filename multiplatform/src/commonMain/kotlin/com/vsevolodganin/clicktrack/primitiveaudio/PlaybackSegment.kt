package com.vsevolodganin.clicktrack.primitiveaudio

import kotlin.time.Duration

class PlaybackSegment(val range: OpenEndRange<Duration>, val heldCueIndex: Int? = null)

class PlayedPosition(val position: Duration, val segment: PlaybackSegment)

fun PlaybackSegment.repeated(): Sequence<PlaybackSegment> = sequence {
    while (true) yield(this@repeated)
}

fun Sequence<PlaybackSegment>.after(startingAt: Duration, elapsed: Duration): Pair<Duration, Sequence<PlaybackSegment>> {
    var position = startingAt
    var left = elapsed
    var passedCount = 0
    val iterator = iterator()
    var segment = iterator.next()
    while (iterator.hasNext() && position + left >= segment.range.endExclusive) {
        left -= segment.range.endExclusive - position
        segment = iterator.next()
        position = segment.range.start
        passedCount += 1
    }
    return position + left to drop(passedCount)
}
