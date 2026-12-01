package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithSpecificId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultBeatsDuration
import com.vsevolodganin.clicktrack.model.DefaultMeasuresDuration
import com.vsevolodganin.clicktrack.model.DefaultTimeDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class ClickTrackToEditStateTest {
    @Test
    fun `given click track when converting to edit state then fields and positions are mapped`() {
        val clickTrack = ClickTrackWithSpecificId(
            ClickTrackId.Database(3),
            ClickTrack(
                name = "Track",
                cues = listOf(
                    Cue(name = null, bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Beats(5)),
                    Cue(name = "B", bpm = 100.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(3.seconds)),
                ),
                loop = true,
                tempoOffset = BeatsPerMinuteOffset(2),
            ),
        )

        val state = clickTrack.toEditState(showForwardButton = true)

        assertEquals(ClickTrackId.Database(3), state.id)
        assertEquals(
            listOf("Track", true, BeatsPerMinuteOffset(2), true),
            listOf(state.name, state.loop, state.tempoOffset, state.showForwardButton),
        )
        assertEquals(listOf("1", "2"), state.cues.map { it.displayPosition })
        assertEquals(listOf("", "B"), state.cues.map { it.name })
        assertEquals(listOf(90, 100), state.cues.map { it.bpm })
    }

    @Test
    fun `given cue with beats duration when converting then other durations use defaults`() {
        val cue = Cue(bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Beats(5))

        val state = cue.toEditState(index = 0)

        assertEquals(CueDuration.Type.BEATS, state.activeDurationType)
        assertEquals(
            listOf(CueDuration.Beats(5), DefaultMeasuresDuration, DefaultTimeDuration),
            listOf(state.beats, state.measures, state.time),
        )
        assertEquals(CueDuration.Beats(5), state.duration)
    }

    @Test
    fun `given cue with measures duration when converting then measures are active`() {
        val cue = Cue(bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(7))

        val state = cue.toEditState(index = 0)

        assertEquals(listOf(DefaultBeatsDuration, CueDuration.Measures(7)), listOf(state.beats, state.measures))
        assertEquals(CueDuration.Measures(7), state.duration)
    }

    @Test
    fun `given cue with time duration when converting then time is active`() {
        val cue = Cue(bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(9.seconds))

        val state = cue.toEditState(index = 0)

        assertEquals(CueDuration.Time(9.seconds), state.duration)
    }
}
