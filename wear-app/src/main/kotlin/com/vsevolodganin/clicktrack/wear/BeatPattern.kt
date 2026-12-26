package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.model.interval
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class Beat(val time: Duration, val accent: BeatAccent)

class BeatPattern private constructor(val isRepeated: Boolean, val beats: (duration: Duration) -> List<Beat>) {
    companion object {
        fun metronome(beatCount: Int, accents: List<BeatAccent>) = BeatPattern(isRepeated = true) { duration ->
            accents.fittedTo(beatCount).mapIndexed { index, accent -> Beat(duration * index / beatCount, accent) }
        }

        fun polyrhythm(polyrhythm: TwoLayerPolyrhythm): BeatPattern {
            val strongSteps = List(polyrhythm.layer1) { it * polyrhythm.layer2 }.toSet()
            val weakSteps = List(polyrhythm.layer2) { it * polyrhythm.layer1 }
            val stepCount = polyrhythm.layer1 * polyrhythm.layer2
            return BeatPattern(isRepeated = true) { duration ->
                (strongSteps + weakSteps).sorted()
                    .map { Beat(duration * it / stepCount, if (it in strongSteps) BeatAccent.STRONG else BeatAccent.WEAK) }
                    .withoutBlurredBeats(duration)
            }
        }

        fun clickTrack(clickTrack: ClickTrack): BeatPattern {
            val beats = buildList {
                var start = Duration.ZERO
                for (cue in clickTrack.cues) {
                    val duration = cue.durationAsTimeWithBpmOffset(clickTrack.tempoOffset)
                    val interval = (cue.bpm + clickTrack.tempoOffset).interval
                    val accents = cue.accents.orEmpty().fittedTo(cue.timeSignature.noteCount.coerceAtLeast(1))
                    val beatCount = ceil(duration / interval - ROUNDING_TOLERANCE).toInt()
                    repeat(beatCount) { add(Beat(start + interval * it, accents[it % accents.size])) }
                    start += duration
                }
            }
            return BeatPattern(isRepeated = clickTrack.loop) { duration ->
                val stretch = duration / clickTrack.durationInTime
                if (stretch == 1.0) beats else beats.map { it.copy(time = it.time * stretch) }
            }
        }

        private const val ROUNDING_TOLERANCE = 1e-6
    }
}

fun List<Beat>.withoutBlurredBeats(duration: Duration): List<Beat> {
    val strongTimes = filter { it.accent == BeatAccent.STRONG }.map { it.time }
    val strongTimesAround = strongTimes + strongTimes.map { it + duration }
    var lastWeakTime: Duration? = null
    return filter { beat ->
        if (beat.accent == BeatAccent.STRONG) return@filter true
        val isDistinct = strongTimesAround.none { (it - beat.time).absoluteValue < MIN_DISTINCT_GAP } &&
            lastWeakTime.let { it == null || beat.time - it >= MIN_DISTINCT_GAP }
        if (isDistinct) lastWeakTime = beat.time
        isDistinct
    }
}

private val MIN_DISTINCT_GAP = 60.milliseconds
