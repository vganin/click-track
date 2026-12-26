package com.vsevolodganin.clicktrack.wear.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class RotaryStepsTest {
    @Test
    fun `given a crown when turned in small movements then they add up to steps`() {
        val steps = RotarySteps(isLowResolution = false, pixelsPerStep = 20f)

        val result = List(5) { steps.add(9f) }

        assertEquals(listOf(0, 0, 1, 0, 1), result)
    }

    @Test
    fun `given a crown when the direction changes then the unfinished movement is dropped`() {
        val steps = RotarySteps(isLowResolution = false, pixelsPerStep = 20f)

        val result = listOf(steps.add(19f), steps.add(-19f), steps.add(-1f))

        assertEquals(listOf(0, 0, -1), result)
    }

    @Test
    fun `given a bezel when it clicks then each click is one step`() {
        val steps = RotarySteps(isLowResolution = true, pixelsPerStep = 20f)

        val result = listOf(steps.add(136f), steps.add(-136f), steps.add(3f))

        assertEquals(listOf(1, -1, 1), result)
    }
}
