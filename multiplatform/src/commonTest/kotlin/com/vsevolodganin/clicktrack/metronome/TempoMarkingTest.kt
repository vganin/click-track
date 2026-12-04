package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals

class TempoMarkingTest {

    @Test
    fun `given slowest tempo when getting marking then it is larghissimo`() {
        val bpm = 1.bpm

        val marking = bpm.tempoMarking

        assertEquals(TempoMarking.LARGHISSIMO, marking)
    }

    @Test
    fun `given tempo at range lower bound when getting marking then that range is used`() {
        val bpm = 120.bpm

        val marking = bpm.tempoMarking

        assertEquals(TempoMarking.ALLEGRO, marking)
    }

    @Test
    fun `given tempo just below range lower bound when getting marking then previous range is used`() {
        val bpm = 119.bpm

        val marking = bpm.tempoMarking

        assertEquals(TempoMarking.MODERATO, marking)
    }

    @Test
    fun `given fastest tempo when getting marking then it is prestissimo`() {
        val bpm = 999.bpm

        val marking = bpm.tempoMarking

        assertEquals(TempoMarking.PRESTISSIMO, marking)
    }
}
