package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.common.BpmValidator
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class TrainingStateValidatorTest {
    private val validator = TrainingStateValidator(BpmValidator())

    @Test
    fun `given valid state ending by tempo when validating then persistable state is produced`() {
        val editState = editState()

        val result = validator.validate(editState)

        assertEquals(emptySet(), result.errors)
        val state = assertNotNull(result.persistableState)
        assertEquals(100.bpm, state.startingTempo)
        assertEquals(TrainingEditState.TrainingMode.INCREASE_TEMPO, state.mode)
        assertEquals(CueDuration.Measures(2), state.segmentLength)
        assertEquals(5.bpm, state.tempoChange)
        assertEquals(150.bpm, assertIs<TrainingValidState.Ending.ByTempo>(state.ending).endingTempo)
        assertEquals(TrainingEndingKind.BY_TEMPO, state.ending.kind)
    }

    @Test
    fun `given state ending by time with invalid ending tempo when validating then ending tempo is ignored`() {
        val editState = editState(endingTempo = 0, endingKind = TrainingEndingKind.BY_TIME)

        val result = validator.validate(editState)

        assertEquals(emptySet(), result.errors)
        val ending = assertIs<TrainingValidState.Ending.ByTime>(assertNotNull(result.persistableState).ending)
        assertEquals(2.minutes, ending.duration)
        assertEquals(TrainingEndingKind.BY_TIME, ending.kind)
    }

    @Test
    fun `given invalid tempos when validating then errors are reported without persistable state`() {
        val editState = editState(startingTempo = 0, tempoChange = 1000, endingTempo = 0)

        val result = validator.validate(editState)

        assertNull(result.persistableState)
        assertEquals(
            setOf(TrainingEditState.Error.STARTING_TEMPO, TrainingEditState.Error.TEMPO_CHANGE, TrainingEditState.Error.ENDING_TEMPO),
            result.errors,
        )
    }

    @Test
    fun `given increasing training with ending not above start when validating then ending is unreachable`() {
        val editState = editState(startingTempo = 150, endingTempo = 150)

        val result = validator.validate(editState)

        assertNull(result.persistableState)
        assertEquals(setOf(TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE), result.errors)
    }

    @Test
    fun `given decreasing training with ending above start when validating then ending is unreachable`() {
        val editState = editState(mode = TrainingEditState.TrainingMode.DECREASE_TEMPO, startingTempo = 100, endingTempo = 150)

        val result = validator.validate(editState)

        assertNull(result.persistableState)
        assertEquals(setOf(TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE), result.errors)
    }

    @Test
    fun `given decreasing training with ending below start when validating then persistable state is produced`() {
        val editState = editState(mode = TrainingEditState.TrainingMode.DECREASE_TEMPO, startingTempo = 150, endingTempo = 100)

        val result = validator.validate(editState)

        assertEquals(emptySet(), result.errors)
        assertNotNull(result.persistableState)
    }

    @Test
    fun `given unreachable tempo ending while ending by time when validating then it is ignored`() {
        val editState = editState(startingTempo = 150, endingTempo = 100, endingKind = TrainingEndingKind.BY_TIME)

        val result = validator.validate(editState)

        assertEquals(emptySet(), result.errors)
        assertNotNull(result.persistableState)
    }

    @Test
    fun `given each active segment type when reading segment length then matching duration is returned`() {
        val states = CueDuration.Type.entries.map { editState().copy(activeSegmentLengthType = it) }

        val lengths = states.map { it.segmentLength }

        assertEquals(listOf(CueDuration.Beats(3), CueDuration.Measures(2), CueDuration.Time(30.seconds)), lengths)
    }

    @Test
    fun `given ending by tempo when reading ending then tempo ending is returned`() {
        val state = editState(endingKind = TrainingEndingKind.BY_TEMPO)

        val ending = state.ending

        assertSame(state.endingByTempo, ending)
        assertEquals(TrainingEndingKind.BY_TEMPO, ending.kind)
    }

    @Test
    fun `given ending by time when reading ending then time ending is returned`() {
        val state = editState(endingKind = TrainingEndingKind.BY_TIME)

        val ending = state.ending

        assertSame(state.endingByTime, ending)
        assertEquals(TrainingEndingKind.BY_TIME, ending.kind)
    }

    @Test
    fun `given defaults when reading them then default endings are used`() {
        val defaults = DefaultEndingByTempo to DefaultEndingByTime

        val values = defaults.first.endingTempo to defaults.second.duration

        assertEquals(160 to 4.minutes, values)
    }

    private fun editState(
        mode: TrainingEditState.TrainingMode = TrainingEditState.TrainingMode.INCREASE_TEMPO,
        startingTempo: Int = 100,
        tempoChange: Int = 5,
        endingTempo: Int = 150,
        endingKind: TrainingEndingKind = TrainingEndingKind.BY_TEMPO,
    ) = TrainingEditState(
        startingTempo = startingTempo,
        mode = mode,
        activeSegmentLengthType = CueDuration.Type.MEASURES,
        segmentLengthBeats = CueDuration.Beats(3),
        segmentLengthMeasures = CueDuration.Measures(2),
        segmentLengthTime = CueDuration.Time(30.seconds),
        tempoChange = tempoChange,
        activeEndingKind = endingKind,
        endingByTempo = TrainingEditState.Ending.ByTempo(endingTempo),
        endingByTime = TrainingEditState.Ending.ByTime(2.minutes),
        errors = emptySet(),
    )
}
