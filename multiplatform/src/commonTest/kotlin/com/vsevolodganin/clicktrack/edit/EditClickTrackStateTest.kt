package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithSpecificId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class EditClickTrackStateTest {
    @Test
    fun `given measures cue when measuring duration then tempo offset is applied`() {
        val cue = Cue(bpm = 118.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(2)).toEditState(index = 0)

        val duration = cue.durationAsTime(BeatsPerMinuteOffset(2))

        assertEquals(4.seconds, duration)
    }

    @Test
    fun `given time cue when measuring duration then tempo offset is ignored`() {
        val cue = Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(7.seconds)).toEditState(index = 0)

        val duration = cue.durationAsTime(BeatsPerMinuteOffset(20))

        assertEquals(7.seconds, duration)
    }

    @Test
    fun `given several cues when measuring total duration then cue durations are summed`() {
        val state = ClickTrackWithSpecificId(
            ClickTrackId.Database(1),
            ClickTrack(
                name = "Track",
                cues = listOf(
                    Cue(bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Beats(5)),
                    Cue(bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Measures(2)),
                    Cue(bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(4.seconds)),
                ),
                loop = false,
            ),
        ).toEditState(showForwardButton = false)

        val total = state.totalDuration

        assertEquals(15.seconds, total)
    }
}
