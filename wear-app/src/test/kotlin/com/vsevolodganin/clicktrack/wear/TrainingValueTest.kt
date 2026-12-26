package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class TrainingValueTest {
    private val settings = TrainingSettings(
        startingTempo = 120.bpm,
        mode = TrainingMode.INCREASE_TEMPO,
        tempoChange = 5.bpm,
        segmentLength = CueDuration.Measures(4),
        endingKind = TrainingEndingKind.BY_TEMPO,
        endingTempo = 121.bpm,
        endingTime = 60.seconds,
    )

    @Test
    fun `given training up to a tempo when that tempo falls below the start then it slows down`() {
        val changed = settings.changed(TrainingValue.ENDING, -2)

        assertEquals(119.bpm, changed.endingTempo)
        assertEquals(TrainingMode.DECREASE_TEMPO, changed.mode)
    }

    @Test
    fun `given training for a time when its ending is changed then the time changes`() {
        val changed = settings.withEndingKind(TrainingEndingKind.BY_TIME).changed(TrainingValue.ENDING, 5)

        assertEquals(65.seconds, changed.endingTime)
        assertEquals(121.bpm, changed.endingTempo)
    }

    @Test
    fun `given the smallest tempo change when it is decreased then it stays`() {
        val changed = settings.copy(tempoChange = 1.bpm).changed(TrainingValue.TEMPO_CHANGE, -1)

        assertEquals(1.bpm, changed.tempoChange)
    }
}
