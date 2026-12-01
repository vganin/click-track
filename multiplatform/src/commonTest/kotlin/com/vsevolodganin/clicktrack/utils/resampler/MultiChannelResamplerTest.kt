package com.vsevolodganin.clicktrack.utils.resampler

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MultiChannelResamplerTest {
    @Test
    fun `given empty input when resampling then output is empty`() {
        val resampler = resampler(channelCount = 2, inputRate = 44100, outputRate = 48000, quality = MultiChannelResampler.Quality.Medium)

        val output = resampler.resample(FloatArray(0))

        assertEquals(0, output.size)
    }

    @Test
    fun `given input shorter than one frame when resampling then output is empty`() {
        val resampler = resampler(channelCount = 2, inputRate = 44100, outputRate = 48000, quality = MultiChannelResampler.Quality.Medium)

        val output = resampler.resample(FloatArray(1))

        assertEquals(0, output.size)
    }

    @Test
    fun `given each quality when creating resampler then number of taps grows`() {
        val qualities = MultiChannelResampler.Quality.entries

        val taps = qualities.map { resampler(channelCount = 1, inputRate = 1, outputRate = 1, quality = it).numTaps }

        assertEquals(listOf(2, 4, 8, 16, 32), taps)
    }

    @Test
    fun `given explicit taps when creating resampler then parameters and default cutoff are exposed`() {
        val taps = 4

        val resampler = MultiChannelResampler(channelCount = 1, inputRate = 1, outputRate = 2, numTaps = taps)

        assertEquals(MultiChannelResampler.DEFAULT_NORMALIZED_CUTOFF, resampler.normalizedCutoff)
        assertEquals(listOf(1, 1, 2, 4), listOf(resampler.channelCount, resampler.inputRate, resampler.outputRate, resampler.numTaps))
    }

    @Test
    fun `given same input and output rate when resampling then signal is kept`() {
        val input = sine(frames = 200, rate = 48000, frequency = 440.0)
        val resampler = resampler(channelCount = 1, inputRate = 48000, outputRate = 48000, quality = MultiChannelResampler.Quality.High)

        val output = resampler.resample(input)

        assertEquals(input.size, output.size)
        input.indices.forEach { assertEquals(input[it], output[it], 1e-3f) }
    }

    @Test
    fun `given stereo signal with silent channel when upsampling twice then frames double and channels stay independent`() {
        val left = sine(frames = 400, rate = 22050, frequency = 300.0)
        val input = FloatArray(left.size * 2) { if (it % 2 == 0) left[it / 2] else 0f }
        val resampler = resampler(channelCount = 2, inputRate = 22050, outputRate = 44100, quality = MultiChannelResampler.Quality.Best)

        val output = resampler.resample(input)

        assertEquals(input.size * 2, output.size)
        assertTrue(output.filterIndexed { index, _ -> index % 2 == 1 }.all { it == 0f })
        val expected = sine(frames = 800, rate = 44100, frequency = 300.0)
        (100 until 700).forEach { frame -> assertEquals(expected[frame], output[frame * 2], 0.05f) }
    }

    @Test
    fun `given frequency above new nyquist when downsampling then it is attenuated`() {
        val input = sine(frames = 4800, rate = 48000, frequency = 15000.0)
        val resampler = resampler(channelCount = 1, inputRate = 48000, outputRate = 16000, quality = MultiChannelResampler.Quality.Best)

        val output = resampler.resample(input)

        assertEquals(1600, output.size)
        assertTrue(output.drop(100).dropLast(100).maxOf { abs(it) } < 0.5f)
    }

    @Test
    fun `given fastest quality when resampling to uneven rate then finite samples are produced`() {
        val input = sine(frames = 100, rate = 8000, frequency = 100.0)
        val resampler = resampler(channelCount = 1, inputRate = 8000, outputRate = 11025, quality = MultiChannelResampler.Quality.Fastest)

        val output = resampler.resample(input)

        assertEquals(137, output.size)
        assertTrue(output.all { it.isFinite() })
    }

    private fun resampler(channelCount: Int, inputRate: Int, outputRate: Int, quality: MultiChannelResampler.Quality) =
        MultiChannelResampler(channelCount = channelCount, inputRate = inputRate, outputRate = outputRate, quality = quality)

    private fun sine(frames: Int, rate: Int, frequency: Double) = FloatArray(frames) {
        sin(2 * PI * frequency * it / rate).toFloat()
    }
}
