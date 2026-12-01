package com.vsevolodganin.clicktrack.metronome

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BpmMeterTest {
    private val bpmMeter = BpmMeter()

    @Test
    fun `given no taps when calculating then tempo is unknown`() {
        val meter = bpmMeter

        val bpm = meter.calculateBpm()

        assertNull(bpm)
    }

    @Test
    fun `given two taps when calculating then tempo is unknown`() {
        repeat(2) { bpmMeter.addTap() }

        val bpm = bpmMeter.calculateBpm()

        assertNull(bpm)
    }

    @Test
    fun `given three instant taps when calculating then maximum tempo is reported`() {
        repeat(3) { bpmMeter.addTap() }

        val bpm = bpmMeter.calculateBpm()

        assertEquals(BeatsPerMinute.MAX, bpm)
    }

    @Test
    fun `given more taps than history size when calculating then tempo is still reported`() {
        repeat(25) { bpmMeter.addTap() }

        val bpm = bpmMeter.calculateBpm()

        assertEquals(BeatsPerMinute.MAX, bpm)
    }
}
