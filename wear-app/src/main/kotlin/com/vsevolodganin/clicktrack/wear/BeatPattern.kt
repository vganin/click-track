package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.fittedTo
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class Beat(val time: Duration, val accent: BeatAccent)

class BeatPattern private constructor(private val steps: List<Step>, private val stepCount: Int) {
    private class Step(val index: Int, val accent: BeatAccent)

    fun beats(duration: Duration): List<Beat> = steps.map { Beat(duration * it.index / stepCount, it.accent) }

    companion object {
        fun metronome(beatCount: Int, accents: List<BeatAccent>) = BeatPattern(
            steps = accents.fittedTo(beatCount).mapIndexed(::Step),
            stepCount = beatCount,
        )

        fun polyrhythm(polyrhythm: TwoLayerPolyrhythm): BeatPattern {
            val strongSteps = List(polyrhythm.layer1) { it * polyrhythm.layer2 }.toSet()
            val weakSteps = List(polyrhythm.layer2) { it * polyrhythm.layer1 }
            return BeatPattern(
                steps = (strongSteps + weakSteps).sorted().map { Step(it, if (it in strongSteps) BeatAccent.STRONG else BeatAccent.WEAK) },
                stepCount = polyrhythm.layer1 * polyrhythm.layer2,
            )
        }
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
