package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioPlayer
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import io.mockk.every
import io.mockk.mockk
import org.junit.After
import org.junit.Test
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class LatencyTrackerTest : PlatformTest() {
    private var latency = 10
    private val audioPlayer = mockk<PrimitiveAudioPlayer> {
        every { getLatencyMs() } answers { latency }
    }
    private val tracker = LatencyTracker(audioPlayer)

    @After
    fun tearDown() {
        tracker.stop()
    }

    @Test
    fun `given new tracker when reading latency then it is zero`() {
        val state = tracker.latencyState

        val value = state.value

        assertEquals(Duration.ZERO, value)
    }

    @Test
    fun `given tracker when started then latency is measured`() {
        val expected = 10.milliseconds

        tracker.start()
        ShadowLooper.idleMainLooper()

        assertEquals(expected, tracker.latencyState.value)
    }

    @Test
    fun `given started tracker when a second passes then latency is measured again`() {
        tracker.start()
        ShadowLooper.idleMainLooper()
        latency = 20

        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)

        assertEquals(20.milliseconds, tracker.latencyState.value)
    }

    @Test
    fun `given stopped tracker when a second passes then latency is not measured`() {
        tracker.start()
        ShadowLooper.idleMainLooper()
        tracker.stop()
        latency = 30

        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS)

        assertEquals(10.milliseconds, tracker.latencyState.value)
    }

    @Test
    fun `given started tracker when started again then latency is still measured`() {
        tracker.start()

        tracker.start()
        ShadowLooper.idleMainLooper()

        assertEquals(10.milliseconds, tracker.latencyState.value)
    }
}
