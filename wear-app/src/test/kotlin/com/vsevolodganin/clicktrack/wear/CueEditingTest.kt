package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.edit.CueLengthConverter
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals

class CueEditingTest {
    private val cue = DefaultCue.copy(bpm = 97.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(5))

    @Test
    fun `given a cue length when switching through all units then it returns to the same length`() {
        val converter = CueLengthConverter()

        val result = (1..3).fold(cue) { cue, _ -> cue.withNextLengthUnit(converter) }

        assertEquals(cue, result)
    }

    @Test
    fun `given a time signature when switching through all note values then it returns to the same one`() {
        val noteValues = generateSequence(cue) { it.withNextNoteValue() }.map { it.timeSignature.noteValue }

        assertEquals(listOf(4, 8, 16, 32, 1, 2, 4), noteValues.take(7).toList())
    }

    @Test
    fun `given values at their limits when changing them then they stay in range`() {
        val shortest = cue.copy(timeSignature = TimeSignature(1, 4), bpm = 1.bpm, duration = CueDuration.Beats(1))

        val result = CueValue.entries.fold(shortest) { cue, value -> cue.changed(value, -1) }

        assertEquals(shortest, result)
    }
}
