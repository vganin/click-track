package com.vsevolodganin.clicktrack.crash

import kotlin.experimental.ExperimentalNativeApi
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import platform.Foundation.NSNumber

@OptIn(ExperimentalNativeApi::class)
class ThrowableNSExceptionTest {
    @Test
    fun `given an exception when converting then the type and message are kept`() {
        val throwable = IllegalStateException("Broken")

        val exception = throwable.toNSException()

        assertEquals("kotlin.IllegalStateException", exception.name)
        assertEquals("Broken", exception.reason)
    }

    @Test
    fun `given an exception without a message when converting then the reason is empty`() {
        val throwable = IllegalStateException()

        val exception = throwable.toNSException()

        assertEquals("", exception.reason)
    }

    @Test
    fun `given an exception with causes when converting then the reason lists them`() {
        val throwable = IllegalStateException("Outer", IllegalArgumentException("Middle", NullPointerException()))

        val exception = throwable.toNSException()

        assertEquals(
            "Outer\nCaused by: kotlin.IllegalArgumentException: Middle\nCaused by: kotlin.NullPointerException",
            exception.reason,
        )
    }

    @Test
    fun `given exceptions that cause each other when converting then each is listed once`() {
        val inner = CyclicException("Inner")
        val outer = IllegalStateException("Outer", inner)
        inner.cyclicCause = outer

        val exception = outer.toNSException()

        assertEquals("Outer\nCaused by: ${CyclicException::class.qualifiedName}: Inner", exception.reason)
    }

    @Test
    fun `given an exception when converting then the stack trace starts where it was created`() {
        val throwable = IllegalStateException("Broken")

        val addresses = throwable.toNSException().callStackReturnAddresses().map { (it as NSNumber).unsignedLongLongValue.toLong() }

        val firstFrame = throwable.getStackTrace()[throwable.getStackTraceAddresses().indexOf(addresses.first())]
        assertFalse("#<init>" in firstFrame)
        assertContains(firstFrame, "ThrowableNSExceptionTest")
    }

    @Test
    fun `given a cause that shares its callers when merging stack traces then the shared frames are listed once`() {
        val outer = listOf(1L, 2L, 3L)
        val cause = listOf(4L, 5L, 2L, 3L)

        val merged = mergeStackTraces(listOf(outer, cause))

        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), merged)
    }

    private class CyclicException(message: String) : Exception(message) {
        var cyclicCause: Throwable? = null
        override val cause: Throwable? get() = cyclicCause
    }
}
