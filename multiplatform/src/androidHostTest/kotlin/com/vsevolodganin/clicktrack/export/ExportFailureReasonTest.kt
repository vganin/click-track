package com.vsevolodganin.clicktrack.export

import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Test

class ExportFailureReasonTest {
    @Test
    fun `given almost full storage when export fails then storage is the reason`() {
        val usableBytes = 5L * 1024 * 1024

        val reason = ExportFailureReason.of(3.minutes, usableBytes)

        assertEquals(ExportFailureReason.NOT_ENOUGH_STORAGE, reason)
    }

    @Test
    fun `given space for one copy of a long track when export fails then storage is the reason`() {
        val usableBytes = 500L * 1024 * 1024

        val reason = ExportFailureReason.of(10.hours, usableBytes)

        assertEquals(ExportFailureReason.NOT_ENOUGH_STORAGE, reason)
    }

    @Test
    fun `given enough storage when export fails then reason is unknown`() {
        val usableBytes = 500L * 1024 * 1024

        val reason = ExportFailureReason.of(3.minutes, usableBytes)

        assertEquals(ExportFailureReason.UNKNOWN, reason)
    }
}
