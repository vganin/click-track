package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.edit.EditClickTrackState
import com.vsevolodganin.clicktrack.edit.EditCueState
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class ClickTrackValidatorTest {
    private val validator = ClickTrackValidator(BpmValidator())

    @Test
    fun `given valid edit state when validating then trimmed click track is produced without errors`() {
        val state = editState(cue(bpm = 100, type = CueDuration.Type.BEATS))

        val result = validator.validate(state)

        assertEquals(
            ClickTrack(
                name = "Track",
                cues = listOf(
                    Cue(
                        name = "Cue",
                        bpm = 100.bpm,
                        timeSignature = TimeSignature(3, 4),
                        duration = CueDuration.Beats(2),
                        pattern = NotePattern.TRIPLET_X1,
                    ),
                ),
                loop = true,
                tempoOffset = BeatsPerMinuteOffset(5),
            ),
            result.validClickTrack,
        )
        assertEquals(listOf(emptySet()), result.cueValidationResults.map { it.errors })
    }

    @Test
    fun `given cue with invalid bpm when validating then error is reported and bpm is coerced`() {
        val state = editState(cue(bpm = 0, type = CueDuration.Type.BEATS))

        val result = validator.validate(state)

        assertEquals(setOf(EditCueState.Error.BPM), result.cueValidationResults.single().errors)
        assertEquals(1.bpm, result.validClickTrack.cues.single().bpm)
    }

    @Test
    fun `given cues with each duration type when validating then active duration is used`() {
        val state = editState(*CueDuration.Type.entries.map { cue(bpm = 100, type = it) }.toTypedArray())

        val result = validator.validate(state)

        assertEquals(
            listOf(CueDuration.Beats(2), CueDuration.Measures(3), CueDuration.Time(4.seconds)),
            result.validClickTrack.cues.map { it.duration },
        )
    }

    private fun editState(vararg cues: EditCueState) = EditClickTrackState(
        id = ClickTrackId.Database(1),
        name = "  Track  ",
        loop = true,
        tempoOffset = BeatsPerMinuteOffset(5),
        cues = cues.toList(),
        showForwardButton = false,
    )

    private fun cue(bpm: Int, type: CueDuration.Type) = EditCueState(
        displayPosition = "1",
        name = " Cue ",
        bpm = bpm,
        timeSignature = TimeSignature(3, 4),
        activeDurationType = type,
        beats = CueDuration.Beats(2),
        measures = CueDuration.Measures(3),
        time = CueDuration.Time(4.seconds),
        pattern = NotePattern.TRIPLET_X1,
        errors = emptySet(),
    )
}
