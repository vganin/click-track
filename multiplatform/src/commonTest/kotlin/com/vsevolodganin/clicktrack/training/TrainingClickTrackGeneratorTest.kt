package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.training.TrainingEditState.TrainingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class TrainingClickTrackGeneratorTest {
    private val generator = TrainingClickTrackGenerator()

    @Test
    fun `given training state and name when generating then non looped click track with given name is produced`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 15, ending = TrainingValidState.Ending.ByTempo(130.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals("Training", clickTrack.name)
        assertEquals(false, clickTrack.loop)
        assertEquals(true, clickTrack.cues.all { it.duration == CueDuration.Measures(1) && it.timeSignature == TimeSignature(4, 4) })
    }

    @Test
    fun `given increasing training ending by tempo when generating then tempo grows until ending tempo`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 15, ending = TrainingValidState.Ending.ByTempo(130.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(100, 115, 130), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given increasing training with ending below start when generating then there are no cues`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 140, change = 10, ending = TrainingValidState.Ending.ByTempo(130.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(emptyList(), clickTrack.cues)
    }

    @Test
    fun `given decreasing training ending by tempo when generating then tempo falls until ending tempo`() {
        val state = state(TrainingMode.DECREASE_TEMPO, start = 130, change = 10, ending = TrainingValidState.Ending.ByTempo(100.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(130, 120, 110, 100), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given decrement exceeding tempo when generating decreasing training then it jumps to ending tempo`() {
        val state = state(TrainingMode.DECREASE_TEMPO, start = 15, change = 10, ending = TrainingValidState.Ending.ByTempo(1.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(15, 5, 1), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given decreasing training with ending above start when generating then there are no cues`() {
        val state = state(TrainingMode.DECREASE_TEMPO, start = 100, change = 10, ending = TrainingValidState.Ending.ByTempo(130.bpm))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(emptyList(), clickTrack.cues)
    }

    @Test
    fun `given increasing training ending by time when generating then last segment is trimmed`() {
        val state = state(
            TrainingMode.INCREASE_TEMPO,
            start = 60,
            change = 60,
            ending = TrainingValidState.Ending.ByTime(5.seconds),
            segment = CueDuration.Time(2.seconds),
        )

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(60, 120, 180), clickTrack.cues.map { it.bpm.value })
        assertEquals(
            listOf(CueDuration.Time(2.seconds), CueDuration.Time(2.seconds), CueDuration.Time(1.seconds)),
            clickTrack.cues.map { it.duration },
        )
    }

    @Test
    fun `given increasing training reaching maximum tempo when generating then maximum tempo is held until the end`() {
        val state = state(
            TrainingMode.INCREASE_TEMPO,
            start = 990,
            change = 10,
            ending = TrainingValidState.Ending.ByTime(10.seconds),
            segment = CueDuration.Time(2.seconds),
        )

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(990, BeatsPerMinute.MAX.value), clickTrack.cues.map { it.bpm.value })
        assertEquals(CueDuration.Time(8.seconds), clickTrack.cues.last().duration)
    }

    @Test
    fun `given decreasing training ending by time when generating then last segment is trimmed`() {
        val state = state(
            TrainingMode.DECREASE_TEMPO,
            start = 180,
            change = 60,
            ending = TrainingValidState.Ending.ByTime(3.seconds),
            segment = CueDuration.Time(2.seconds),
        )

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(180, 120), clickTrack.cues.map { it.bpm.value })
        assertEquals(CueDuration.Time(1.seconds), clickTrack.cues.last().duration)
    }

    @Test
    fun `given decrement exceeding tempo when generating decreasing training by time then tempo is held until the end`() {
        val state = state(
            TrainingMode.DECREASE_TEMPO,
            start = 120,
            change = 60,
            ending = TrainingValidState.Ending.ByTime(5.seconds),
            segment = CueDuration.Time(2.seconds),
        )

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(120, 60), clickTrack.cues.map { it.bpm.value })
        assertEquals(CueDuration.Time(3.seconds), clickTrack.cues.last().duration)
    }

    @Test
    fun `given time signature when generating then every cue uses it`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 15, ending = TrainingValidState.Ending.ByTempo(130.bpm))
            .copy(timeSignature = TimeSignature(3, 4))

        val clickTrack = generator.generate(state, "Training")

        assertEquals(List(3) { TimeSignature(3, 4) }, clickTrack.cues.map { it.timeSignature })
    }

    @Test
    fun `given pyramid training ending by tempo when generating then tempo climbs and comes back down`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 15, ending = TrainingValidState.Ending.ByTempo(130.bpm))
            .copy(rampShape = TrainingRampShape.PYRAMID)

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(100, 115, 130, 115, 100), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given increasing sawtooth training ending by tempo when generating then it takes two steps forward and one back`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 10, ending = TrainingValidState.Ending.ByTempo(130.bpm))
            .copy(rampShape = TrainingRampShape.SAWTOOTH)

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(100, 120, 110, 130), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given decreasing sawtooth training ending by tempo when generating then it takes two steps down and one up`() {
        val state = state(TrainingMode.DECREASE_TEMPO, start = 130, change = 10, ending = TrainingValidState.Ending.ByTempo(100.bpm))
            .copy(rampShape = TrainingRampShape.SAWTOOTH)

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(130, 110, 120, 100), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given sawtooth training ending by time when generating then tempo zigzags until time runs out`() {
        val state = state(
            TrainingMode.INCREASE_TEMPO,
            start = 60,
            change = 10,
            ending = TrainingValidState.Ending.ByTime(8.seconds),
            segment = CueDuration.Time(2.seconds),
        ).copy(rampShape = TrainingRampShape.SAWTOOTH)

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(60, 80, 70, 90), clickTrack.cues.map { it.bpm.value })
    }

    @Test
    fun `given pyramid training ending by time when generating then second half mirrors the first`() {
        val state = state(
            TrainingMode.INCREASE_TEMPO,
            start = 60,
            change = 60,
            ending = TrainingValidState.Ending.ByTime(6.seconds),
            segment = CueDuration.Time(2.seconds),
        ).copy(rampShape = TrainingRampShape.PYRAMID)

        val clickTrack = generator.generate(state, "Training")

        assertEquals(listOf(60, 120, 120, 60), clickTrack.cues.map { it.bpm.value })
        assertEquals(
            listOf(CueDuration.Time(2.seconds), CueDuration.Time(1.seconds), CueDuration.Time(1.seconds), CueDuration.Time(2.seconds)),
            clickTrack.cues.map { it.duration },
        )
    }

    @Test
    fun `given training when generating preview then each step lasts two beats`() {
        val state = state(TrainingMode.INCREASE_TEMPO, start = 100, change = 15, ending = TrainingValidState.Ending.ByTempo(130.bpm))

        val preview = generator.generatePreview(state, "Preview")

        assertEquals(listOf(100, 115, 130), preview.cues.map { it.bpm.value })
        assertEquals(List(3) { CueDuration.Beats(TRAINING_PREVIEW_BEATS_PER_STEP) }, preview.cues.map { it.duration })
        assertEquals(false, preview.loop)
    }

    private fun state(
        mode: TrainingMode,
        start: Int,
        change: Int,
        ending: TrainingValidState.Ending,
        segment: CueDuration = CueDuration.Measures(1),
    ) = TrainingValidState(
        startingTempo = start.bpm,
        mode = mode,
        segmentLength = segment,
        tempoChange = change.bpm,
        ending = ending,
    )
}
