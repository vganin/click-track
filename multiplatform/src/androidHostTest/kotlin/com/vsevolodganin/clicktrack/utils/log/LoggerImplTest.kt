package com.vsevolodganin.clicktrack.utils.log

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Test
import org.robolectric.shadows.ShadowLog
import kotlin.test.assertEquals
import kotlin.test.assertSame

class LoggerImplTest : PlatformTest() {
    private val crashlytics = mockk<FirebaseCrashlytics>(relaxed = true)
    private val recorded = slot<Throwable>()

    private fun logger(isDebug: Boolean) = LoggerImpl(
        crashlytics,
        mockk<ApplicationBuildConfig> { every { this@mockk.isDebug } returns isDebug },
    ).also { every { crashlytics.recordException(capture(recorded)) } returns Unit }

    @Test
    fun `given release build when logging error then non fatal is recorded with tag`() {
        val cause = IllegalStateException()

        logger(isDebug = false).logError("Tag", "Message", cause)

        verify { crashlytics.setCustomKey("Tag", "Tag") }
        assertEquals("Message", recorded.captured.message)
        assertSame(cause, recorded.captured.cause)
        assertEquals(emptyList(), ShadowLog.getLogsForTag("ClickTrack::Tag"))
    }

    @Test
    fun `given debug build when logging error without cause then it is also written to logcat`() {
        val logger = logger(isDebug = true)

        logger.logError("Tag", "Message")

        assertEquals(listOf("Message"), ShadowLog.getLogsForTag("ClickTrack::Tag").map { it.msg })
    }
}
