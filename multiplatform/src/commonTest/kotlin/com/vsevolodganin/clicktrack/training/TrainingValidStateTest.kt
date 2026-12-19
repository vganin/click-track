package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

class TrainingValidStateTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `given state stored before time signature and ramp shape existed when decoding then defaults are used`() {
        val encoded = json.encodeToJsonElement(
            TrainingValidState.serializer(),
            TrainingValidState(
                startingTempo = 100.bpm,
                mode = TrainingEditState.TrainingMode.INCREASE_TEMPO,
                segmentLength = CueDuration.Measures(2),
                tempoChange = 5.bpm,
                ending = TrainingValidState.Ending.ByTempo(150.bpm),
                timeSignature = TimeSignature(3, 4),
                rampShape = TrainingRampShape.SAWTOOTH,
            ),
        ).jsonObject
        val legacy = JsonObject(encoded - "timeSignature" - "rampShape")

        val decoded = json.decodeFromJsonElement(TrainingValidState.serializer(), legacy)

        assertEquals(TimeSignature(4, 4), decoded.timeSignature)
        assertEquals(TrainingRampShape.LINEAR, decoded.rampShape)
        assertEquals(150.bpm, (decoded.ending as TrainingValidState.Ending.ByTempo).endingTempo)
    }
}
