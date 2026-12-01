package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals

class BeatsPerMinuteOffsetTest {
    @Test
    fun `given zero offset when reading value then it is zero`() {
        val offset = BeatsPerMinuteOffset.ZERO

        val value = offset.value

        assertEquals(0, value)
    }

    @Test
    fun `given offset when adding and subtracting int then offset is produced`() {
        val offset = BeatsPerMinuteOffset(10)

        val result = listOf(offset + 5, offset - 15)

        assertEquals(listOf(BeatsPerMinuteOffset(15), BeatsPerMinuteOffset(-5)), result)
    }

    @Test
    fun `given two offsets when adding and subtracting then coerced tempo is produced`() {
        val offset = BeatsPerMinuteOffset(30)

        val result = listOf(
            offset + BeatsPerMinuteOffset(20),
            offset - BeatsPerMinuteOffset(20),
            BeatsPerMinuteOffset(-10) + BeatsPerMinuteOffset(-20),
        )

        assertEquals(listOf(50.bpm, 10.bpm, BeatsPerMinute.MIN), result)
    }
}
