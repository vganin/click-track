package com.vsevolodganin.clicktrack.utils.coroutine

import android.os.Process
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Test
import kotlin.test.assertTrue

class SingleThreadCoroutineDispatcherTest : PlatformTest() {
    @Test
    fun `given named dispatcher when running work then it runs on named thread`() {
        val dispatcher = createSingleThreadCoroutineDispatcher("Worker", Process.THREAD_PRIORITY_AUDIO)

        val threadName = runBlocking { withContext(dispatcher) { Thread.currentThread().name } }

        assertTrue(threadName.startsWith("Worker"))
    }
}
