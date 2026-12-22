package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TrainingSettingsTest {
    private val settings = TrainingSettings(
        startingTempo = 120.bpm,
        mode = TrainingMode.INCREASE_TEMPO,
        tempoChange = 5.bpm,
        segmentLength = CueDuration.Measures(4),
        endingKind = TrainingEndingKind.BY_TEMPO,
        endingTempo = 160.bpm,
    )

    @Test
    fun `given ending at tempo when starting above it then tempo slows down`() {
        val changed = settings.withStartingTempo(200.bpm)

        assertEquals(TrainingMode.DECREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given slowing down when ending tempo rises above start then tempo speeds up`() {
        val slowingDown = settings.withEndingTempo(80.bpm)

        val changed = slowingDown.withEndingTempo(130.bpm)

        assertEquals(TrainingMode.DECREASE_TEMPO, slowingDown.mode)
        assertEquals(TrainingMode.INCREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given slowing down when switching to ending after time then it keeps slowing down`() {
        val slowingDown = settings.withEndingTempo(80.bpm)

        val changed = slowingDown.withEndingKind(TrainingEndingKind.BY_TIME)

        assertEquals(TrainingMode.DECREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given ending after time when choosing to slow down then tempo slows down`() {
        val endingAfterTime = settings.withEndingKind(TrainingEndingKind.BY_TIME)

        val changed = endingAfterTime.withMode(TrainingMode.DECREASE_TEMPO)

        assertEquals(TrainingMode.DECREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given slowing down after time when switching to a higher ending tempo then tempo speeds up`() {
        val slowingDown = settings.withEndingKind(TrainingEndingKind.BY_TIME).withMode(TrainingMode.DECREASE_TEMPO)

        val changed = slowingDown.withEndingKind(TrainingEndingKind.BY_TEMPO)

        assertEquals(TrainingMode.INCREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given ending times when stepping down then they shrink by one second and stop at one second`() {
        val times = listOf(4.minutes, 10.seconds, 2.seconds, 1.seconds)

        val changed = times.map { settings.copy(endingTime = it).withEndingTimeSteppedBy(-1).endingTime }

        assertEquals(listOf(239.seconds, 9.seconds, 1.seconds, 1.seconds), changed)
    }

    @Test
    fun `given ending time when stepping up then it grows by one second`() {
        val fourMinutes = settings.copy(endingTime = 4.minutes)

        val changed = fourMinutes.withEndingTimeSteppedBy(1)

        assertEquals(241.seconds, changed.endingTime)
    }

    @Test
    fun `given stored zero ending time when reading it then it becomes one second`() {
        val stored = settings.copy(endingKind = TrainingEndingKind.BY_TIME, endingTime = 0.seconds).toValidState()

        val read = stored.toSettings()

        assertEquals(1.seconds, read.endingTime)
    }

    @Test
    fun `given bars when choosing other length types then typical lengths are used`() {
        val types = listOf(CueDuration.Type.BEATS, CueDuration.Type.TIME, CueDuration.Type.MEASURES)

        val lengths = types.map { settings.withSegmentLengthType(it).segmentLength }

        assertEquals(listOf(CueDuration.Beats(16), CueDuration.Time(10.seconds), CueDuration.Measures(4)), lengths)
    }

    @Test
    fun `given settings with either ending when converting to stored state and back then they are the same`() {
        val variants = listOf(settings, settings.copy(endingKind = TrainingEndingKind.BY_TIME, endingTime = 2.minutes))

        val restored = variants.map { it.toValidState().toSettings() }

        assertEquals(variants, restored)
    }

    @Test
    fun `given stored direction that contradicts tempos when reading it then direction follows tempos`() {
        val stored = settings.toValidState().copy(mode = TrainingMode.DECREASE_TEMPO)

        val restored = stored.toSettings()

        assertEquals(TrainingMode.INCREASE_TEMPO, restored.mode)
    }
}
