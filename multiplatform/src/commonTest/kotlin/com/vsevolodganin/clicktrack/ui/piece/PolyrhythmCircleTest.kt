package com.vsevolodganin.clicktrack.ui.piece

import kotlin.test.Test
import kotlin.test.assertEquals

class PolyrhythmCircleTest {
    @Test
    fun `given hand on a dot when calculating pulse then it is the strongest`() {
        val dotPhase = 0.5f

        val pulse = dotPulse(phase = 0.5f, dotPhase = dotPhase)

        assertEquals(1f, pulse)
    }

    @Test
    fun `given hand before a dot when calculating pulse then there is none`() {
        val dotPhase = 0.5f

        val pulse = dotPulse(phase = 0.49f, dotPhase = dotPhase)

        assertEquals(0f, pulse)
    }

    @Test
    fun `given hand past the start when calculating pulse of a dot before it then pulse continues over the start`() {
        val dotPhase = 0.97f

        val pulse = dotPulse(phase = 0.03f, dotPhase = dotPhase)

        assertEquals(0.5f, pulse, absoluteTolerance = 0.001f)
    }
}
