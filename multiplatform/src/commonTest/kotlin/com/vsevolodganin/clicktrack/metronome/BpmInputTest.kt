package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BpmInputTest {

    @Test
    fun `given valid number when parsing then it is the tempo`() {
        val text = "132"

        val bpm = bpmFromInput(text)

        assertEquals(132.bpm, bpm)
    }

    @Test
    fun `given zero when parsing then slowest tempo is picked`() {
        val text = "0"

        val bpm = bpmFromInput(text)

        assertEquals(BeatsPerMinute.MIN, bpm)
    }

    @Test
    fun `given highest three digit number when parsing then fastest tempo is picked`() {
        val text = "999"

        val bpm = bpmFromInput(text)

        assertEquals(BeatsPerMinute.MAX, bpm)
    }

    @Test
    fun `given more than three digits when parsing then only first three are used`() {
        val text = "1500"

        val bpm = bpmFromInput(text)

        assertEquals(150.bpm, bpm)
    }

    @Test
    fun `given empty text when parsing then there is no tempo`() {
        val text = ""

        val bpm = bpmFromInput(text)

        assertNull(bpm)
    }

    @Test
    fun `given text with non digits when sanitizing then only digits are kept`() {
        val text = "-1.2,0 "

        val sanitized = sanitizeBpmInput(text)

        assertEquals("120", sanitized)
    }

    @Test
    fun `given too many digits when sanitizing then text is cut to three digits`() {
        val text = "123456"

        val sanitized = sanitizeBpmInput(text)

        assertEquals("123", sanitized)
    }
}
