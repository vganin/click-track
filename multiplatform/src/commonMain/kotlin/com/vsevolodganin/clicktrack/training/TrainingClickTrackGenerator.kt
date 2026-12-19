package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.asTimeGiven
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.training.TrainingEditState.TrainingMode
import dev.zacsweers.metro.Inject
import kotlin.time.Duration

@Inject
class TrainingClickTrackGenerator() {
    fun generate(trainingState: TrainingValidState, name: String): ClickTrack {
        return ClickTrack(
            name = name,
            cues = generateCues(trainingState),
            loop = false,
        )
    }

    fun generatePreview(trainingState: TrainingValidState, name: String): ClickTrack {
        return ClickTrack(
            name = name,
            cues = generateCues(trainingState).map { it.copy(duration = CueDuration.Beats(TRAINING_PREVIEW_BEATS_PER_STEP)) },
            loop = false,
        )
    }

    private fun generateCues(trainingState: TrainingValidState): List<Cue> {
        val ramp = Ramp(
            startingTempo = trainingState.startingTempo,
            tempoChange = trainingState.tempoChange,
            segmentLength = trainingState.segmentLength,
            timeSignature = trainingState.timeSignature,
            mode = trainingState.mode,
        )
        return when (val ending = trainingState.ending) {
            is TrainingValidState.Ending.ByTempo -> when (trainingState.rampShape) {
                TrainingRampShape.LINEAR -> ramp.linearCuesWithTempoEnding(ending.endingTempo)
                TrainingRampShape.PYRAMID -> ramp.linearCuesWithTempoEnding(ending.endingTempo).mirrored()
                TrainingRampShape.SAWTOOTH -> ramp.sawtoothCuesWithTempoEnding(ending.endingTempo)
            }
            is TrainingValidState.Ending.ByTime -> when (trainingState.rampShape) {
                TrainingRampShape.LINEAR -> ramp.cuesWithTimeEnding(ending.duration, ramp.linearTempos())
                TrainingRampShape.PYRAMID -> ramp.cuesWithTimeEnding(ending.duration / 2, ramp.linearTempos()).mirroredWithPeak()
                TrainingRampShape.SAWTOOTH -> ramp.cuesWithTimeEnding(ending.duration, ramp.sawtoothTempos())
            }
        }
    }

    private class Ramp(
        val startingTempo: BeatsPerMinute,
        val tempoChange: BeatsPerMinute,
        val segmentLength: CueDuration,
        val timeSignature: TimeSignature,
        val mode: TrainingMode,
    ) {
        fun cue(bpm: BeatsPerMinute, duration: CueDuration = segmentLength) = Cue(
            bpm = bpm,
            timeSignature = timeSignature,
            duration = duration,
        )

        fun linearCuesWithTempoEnding(endingTempo: BeatsPerMinute): List<Cue> = when (mode) {
            TrainingMode.INCREASE_TEMPO -> increasingCuesWithTempoEnding(endingTempo)
            TrainingMode.DECREASE_TEMPO -> decreasingCuesWithTempoEnding(endingTempo)
        }

        private fun increasingCuesWithTempoEnding(endingTempo: BeatsPerMinute): List<Cue> {
            if (startingTempo > endingTempo) return emptyList()

            return buildList {
                var runningTempo = startingTempo

                while (runningTempo < endingTempo) {
                    this += cue(runningTempo)
                    runningTempo += tempoChange
                }

                this += cue(endingTempo)
            }
        }

        private fun decreasingCuesWithTempoEnding(endingTempo: BeatsPerMinute): List<Cue> {
            if (startingTempo < endingTempo) return emptyList()

            return buildList {
                var runningTempo = startingTempo

                while (runningTempo > endingTempo) {
                    this += cue(runningTempo)

                    if (runningTempo > tempoChange) {
                        runningTempo -= tempoChange
                    } else {
                        break
                    }
                }

                this += cue(endingTempo)
            }
        }

        fun sawtoothCuesWithTempoEnding(endingTempo: BeatsPerMinute): List<Cue> {
            val end = endingTempo.value
            val change = tempoChange.value
            val isIncreasing = mode == TrainingMode.INCREASE_TEMPO
            if (if (isIncreasing) startingTempo.value > end else startingTempo.value < end) return emptyList()

            val tempos = buildList {
                var running = startingTempo.value
                add(running)
                while (running != end) {
                    running = if (isIncreasing) minOf(running + 2 * change, end) else maxOf(running - 2 * change, end)
                    add(running)
                    if (running == end) break
                    running = if (isIncreasing) running - change else running + change
                    add(running)
                }
            }
            return tempos.map { cue(it.bpm) }
        }

        fun linearTempos(): Sequence<RampTempo> = when (mode) {
            TrainingMode.INCREASE_TEMPO -> generateSequence(startingTempo) { it + tempoChange }
                .map { RampTempo(it, isFinal = it >= BeatsPerMinute.MAX) }
            TrainingMode.DECREASE_TEMPO -> generateSequence(startingTempo) { it - tempoChange }
                .map { RampTempo(it, isFinal = it <= tempoChange) }
        }

        fun sawtoothTempos(): Sequence<RampTempo> {
            val sign = when (mode) {
                TrainingMode.INCREASE_TEMPO -> 1
                TrainingMode.DECREASE_TEMPO -> -1
            }
            val range = BeatsPerMinute.VALID_TEMPO_RANGE
            return generateSequence(0) { it + 1 }
                .map { index ->
                    val steps = if (index % 2 == 1) (index + 3) / 2 else index / 2
                    val value = startingTempo.value + sign * steps * tempoChange.value
                    val peakAfterNext = value + sign * 2 * tempoChange.value
                    RampTempo(value.coerceIn(range).bpm, isFinal = peakAfterNext !in range)
                }
        }

        fun cuesWithTimeEnding(endingTime: Duration, tempos: Sequence<RampTempo>): List<Cue> {
            return buildList {
                var runningDuration = Duration.ZERO

                for (tempo in tempos) {
                    if (runningDuration >= endingTime) break

                    if (tempo.isFinal) {
                        this += cue(tempo.bpm, CueDuration.Time(endingTime - runningDuration))
                        break
                    }

                    val segmentLengthAsTime = segmentLength.asTimeGiven(tempo.bpm, timeSignature)
                    val segmentLengthCoerced = if (runningDuration + segmentLengthAsTime <= endingTime) {
                        segmentLength
                    } else {
                        CueDuration.Time(endingTime - runningDuration)
                    }
                    this += cue(tempo.bpm, segmentLengthCoerced)
                    runningDuration += segmentLengthAsTime
                }
            }
        }
    }

    private class RampTempo(val bpm: BeatsPerMinute, val isFinal: Boolean)

    private fun List<Cue>.mirrored(): List<Cue> = this + dropLast(1).asReversed()

    private fun List<Cue>.mirroredWithPeak(): List<Cue> = this + asReversed()
}

const val TRAINING_PREVIEW_BEATS_PER_STEP = 2
