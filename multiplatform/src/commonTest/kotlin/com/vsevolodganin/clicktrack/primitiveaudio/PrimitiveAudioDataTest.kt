package com.vsevolodganin.clicktrack.primitiveaudio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class PrimitiveAudioDataTest {
    @Test
    fun `given twelve bytes in each encoding when counting samples then sample size of encoding is used`() {
        val data = PrimitiveAudioData.Encoding.entries.map { PrimitiveAudioData(ByteArray(12), it, sampleRate = 1, channelCount = 1) }

        val samples = data.map { it.samplesNumber }

        assertEquals(listOf(12, 6, 4, 3, 3), samples)
    }

    @Test
    fun `given duration when converting to samples number then sample rate is applied`() {
        val duration = 500.milliseconds

        val samples = convertDurationToSamplesNumber(duration, 44100)

        assertEquals(22050, samples)
    }

    @Test
    fun `given samples number when converting to duration then sample rate is applied`() {
        val samples = 22050

        val duration = convertSamplesNumberToDuration(samples, 44100)

        assertEquals(500.milliseconds, duration)
    }

    @Test
    fun `given duration when converting to frames number then sample rate is applied`() {
        val duration = 1.seconds

        val frames = convertDurationToFramesNumber(duration, 1000)

        assertEquals(1000, frames)
    }

    @Test
    fun `given frames number when converting to duration then sample rate is applied`() {
        val frames = 500

        val duration = convertFramesNumberToDuration(frames, 1000)

        assertEquals(500.milliseconds, duration)
    }
}
