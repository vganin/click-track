package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class CueSectionTest {
    private val cue = Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(10))
    private val clickTrack = ClickTrack("Track", List(4) { cue }, loop = false)

    @Test
    fun `given section when getting its range then it goes from its first cue to the end of its last one`() {
        val section = CueSection(1, 2)

        val range = clickTrack.rangeOf(section)

        assertEquals(10.seconds..<30.seconds, range)
    }

    @Test
    fun `given no section when getting range then it is the whole track`() {
        val range = clickTrack.rangeOf(null)

        assertEquals(clickTrack.durationInTime, range.endExclusive)
    }

    @Test
    fun `given section reaching beyond the track when fitting then it ends with the last cue`() {
        val fitted = clickTrack.fitted(CueSection(2, 6))

        assertEquals(CueSection(2, 3), fitted)
    }

    @Test
    fun `given section outside the track when fitting then there is none`() {
        val fitted = clickTrack.fitted(CueSection(4, 6))

        assertNull(fitted)
    }

    @Test
    fun `given section without length when fitting then there is none`() {
        val silent = clickTrack.copy(cues = listOf(cue, cue.copy(duration = CueDuration.Beats(0))))

        val fitted = silent.fitted(CueSection(1, 1))

        assertNull(fitted)
    }

    @Test
    fun `given positions around section when finding the nearest ones then they are inside it`() {
        val positions = listOf(5.seconds, 15.seconds, 35.seconds)

        val nearest = positions.map { clickTrack.nearestPositionIn(CueSection(1, 2), it) }

        assertEquals(listOf(10.seconds, 15.seconds, 30.seconds - 1.milliseconds), nearest)
    }

    @Test
    fun `given preselected section when picking two cues backwards then section spans both`() {
        val picker = CueSectionPicker(CueSection(0, 0))

        val picked = picker.pick(3).pick(1)

        assertEquals(CueSection(1, 3), picked.section)
    }

    @Test
    fun `given picked section when picking again then it starts over`() {
        val picker = CueSectionPicker(CueSection(0, 0)).pick(1).pick(3)

        val picked = picker.pick(2)

        assertEquals(CueSection(2, 2), picked.section)
    }
}
