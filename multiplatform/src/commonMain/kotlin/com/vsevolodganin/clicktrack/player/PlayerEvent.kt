package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.AbstractPolyrhythm
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.NoteEvent
import com.vsevolodganin.clicktrack.model.TempoCurve
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.defaultBeatAccent
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.utils.collection.toRoundRobin
import com.vsevolodganin.clicktrack.utils.math.Rational
import com.vsevolodganin.clicktrack.utils.math.ZERO
import com.vsevolodganin.clicktrack.utils.math.compareTo
import com.vsevolodganin.clicktrack.utils.math.over
import com.vsevolodganin.clicktrack.utils.math.plus
import com.vsevolodganin.clicktrack.utils.math.times
import com.vsevolodganin.clicktrack.utils.math.toDouble
import com.vsevolodganin.clicktrack.utils.math.toRational
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PlayerEvent(
    val duration: Duration,
    val soundType: ClickSoundType?,
    val isOnBeat: Boolean = false,
) {
    fun copy(duration: Duration = this.duration, soundType: ClickSoundType? = this.soundType) = PlayerEvent(
        duration = duration,
        soundType = soundType,
        isOnBeat = isOnBeat,
    )
}

fun ClickTrack.toPlayerEvents(): Sequence<PlayerEvent> {
    return cues.asSequence().flatMap { it.toPlayerEvents(tempoOffset) }
}

fun ClickTrack.countInEvents(bars: Int): List<PlayerEvent> {
    val cue = cues.firstOrNull() ?: return emptyList()
    val beatCount = cue.timeSignature.noteCount.coerceAtLeast(0)
    val beatDuration = (cue.bpm + tempoOffset).interval
    return List(bars * beatCount) { beat ->
        PlayerEvent(beatDuration, if (beat % beatCount == 0) ClickSoundType.STRONG else ClickSoundType.WEAK, isOnBeat = true)
    }
}

fun Cue.toPlayerEvents(tempoOffset: BeatsPerMinuteOffset): Sequence<PlayerEvent> {
    val tempoCurve = tempoCurve(tempoOffset)
    val polyrhythm = AbstractPolyrhythm(
        pattern1 = listOf(NoteEvent(timeSignature.noteCount.toRational(), NoteEvent.Type.NOTE)),
        pattern2 = pattern.events,
    )

    return sequence {
        if (polyrhythm.untilFirst > Rational.ZERO) {
            yield(BeatEvent(polyrhythm.untilFirst, null))
        }

        var position = polyrhythm.untilFirst
        for (column in polyrhythm.columns) {
            val soundType = when (accents) {
                null -> if (column.indices.contains(0)) ClickSoundType.STRONG else ClickSoundType.WEAK
                else -> accentedSoundType(position, accents)
            }

            yield(BeatEvent(column.untilNext, soundType, isOnBeat = position.denominator == 1))
            position += column.untilNext
        }
    }.toRoundRobin().toPlayerEvents(tempoCurve).cutAt(tempoCurve.duration)
}

private class BeatEvent(val length: Rational, val soundType: ClickSoundType?, val isOnBeat: Boolean = false)

private fun Sequence<BeatEvent>.toPlayerEvents(tempoCurve: TempoCurve): Sequence<PlayerEvent> {
    if (tempoCurve.isConstant) {
        val beatInterval = tempoCurve.start.interval
        return map { PlayerEvent(beatInterval * it.length, it.soundType, it.isOnBeat) }
    }
    return sequence {
        var beats = 0.0
        var time = Duration.ZERO
        for (event in this@toPlayerEvents) {
            beats += event.length.toDouble()
            val nextTime = tempoCurve.timeAt(beats)
            yield(PlayerEvent(nextTime - time, event.soundType, event.isOnBeat))
            time = nextTime
        }
    }
}

fun TwoLayerPolyrhythm.toPlayerEvents(): Sequence<PlayerEvent> {
    if (!isPlayable()) {
        return emptySequence()
    }

    val tempo = bpm
    val layer1NoteLength = 1.toRational()
    val layer2NoteLength = layer1 over layer2
    val polyrhythm = AbstractPolyrhythm(
        pattern1 = List(layer1) { NoteEvent(layer1NoteLength, NoteEvent.Type.NOTE) },
        pattern2 = List(layer2) { NoteEvent(layer2NoteLength, NoteEvent.Type.NOTE) },
    )

    return sequence {
        val bpmInterval = tempo.interval

        if (polyrhythm.untilFirst > Rational.ZERO) {
            yield(delayEvent(bpmInterval * polyrhythm.untilFirst))
        }

        for (column in polyrhythm.columns) {
            val soundType = when {
                column.indices.contains(0) -> ClickSoundType.STRONG
                else -> ClickSoundType.WEAK
            }

            yield(
                soundEvent(
                    duration = bpmInterval * column.untilNext,
                    soundType = soundType,
                ),
            )
        }
    }
}

fun Sequence<PlayerEvent>.startingAt(startAt: Duration): Sequence<PlayerEvent> {
    var runningDuration = Duration.ZERO
    var dropCount = 0
    for (event in this) {
        if (runningDuration + Const.CLICK_MIN_DELTA > startAt) {
            break
        }
        dropCount += 1
        runningDuration += event.duration
    }

    return sequence {
        yield(delayEvent(duration = (runningDuration - startAt).coerceAtLeast(Duration.ZERO)))
        yieldAll(drop(dropCount))
    }
}

fun Sequence<PlayerEvent>.loop(loop: Boolean): Sequence<PlayerEvent> {
    return if (loop) toRoundRobin() else this
}

private fun Sequence<PlayerEvent>.cutAt(duration: Duration): Sequence<PlayerEvent> {
    return sequence {
        val events = iterator()

        var runningDuration = Duration.ZERO
        while (true) {
            val next = events.next()
            runningDuration += next.duration

            if (runningDuration + Const.CLICK_MIN_DELTA >= duration) {
                if (runningDuration != duration) {
                    yield(next.copy(duration = next.duration - (runningDuration - duration)))
                } else {
                    yield(next)
                }
                return@sequence
            } else {
                yield(next)
            }
        }
    }
}

private fun Cue.accentedSoundType(position: Rational, accents: List<BeatAccent>): ClickSoundType? {
    val beatCount = timeSignature.noteCount
    if (beatCount <= 0) return ClickSoundType.WEAK
    val beatIndex = (position.numerator / position.denominator) % beatCount
    val isOnBeat = position.denominator == 1
    return when (accents.getOrNull(beatIndex) ?: defaultBeatAccent(beatIndex)) {
        BeatAccent.MUTED -> null
        BeatAccent.STRONG -> if (isOnBeat) ClickSoundType.STRONG else ClickSoundType.WEAK
        BeatAccent.WEAK -> ClickSoundType.WEAK
    }
}

private fun soundEvent(duration: Duration, soundType: ClickSoundType) = PlayerEvent(duration, soundType)

private fun delayEvent(duration: Duration) = PlayerEvent(duration, null)

private object Const {
    val CLICK_MIN_DELTA = 1.milliseconds
}
