package com.vsevolodganin.clicktrack.utils.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ClockFormatTest {
    @Test
    fun `given duration under a minute when formatting then minutes are zero`() {
        val duration = 7.9.seconds

        val text = duration.toClockString()

        assertEquals("0:07", text)
    }

    @Test
    fun `given duration over an hour when formatting then hours are shown`() {
        val duration = 1.hours + 2.minutes + 3.seconds

        val text = duration.toClockString()

        assertEquals("1:02:03", text)
    }

    @Test
    fun `given negative duration when formatting then it is zero`() {
        val duration = (-1).seconds

        val text = duration.toClockString()

        assertEquals("0:00", text)
    }
}
