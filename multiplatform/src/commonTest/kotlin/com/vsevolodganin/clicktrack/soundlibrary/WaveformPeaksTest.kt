package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveFloatAudioData
import kotlin.test.Test
import kotlin.test.assertEquals

class WaveformPeaksTest {
    @Test
    fun `given empty audio when computing peaks then no peaks are returned`() {
        val audio = PrimitiveFloatAudioData(FloatArray(0), sampleRate = 44100, channelCount = 1)

        val peaks = waveformPeaks(audio)

        assertEquals(emptyList(), peaks)
    }

    @Test
    fun `given audio with trailing silence when computing peaks then silence is trimmed`() {
        val samples = FloatArray(1000) { index -> if (index < 100) 1f - index / 100f else 0f }
        val audio = PrimitiveFloatAudioData(samples, sampleRate = 44100, channelCount = 1)

        val peaks = waveformPeaks(audio, barCount = 4)

        assertEquals(true, peaks.last() > 0f)
    }

    @Test
    fun `given stereo audio when computing peaks then louder channel wins`() {
        val samples = FloatArray(256) { index -> if (index % 2 == 0) 0.2f else -0.8f }
        val audio = PrimitiveFloatAudioData(samples, sampleRate = 44100, channelCount = 2)

        val peaks = waveformPeaks(audio, barCount = 2)

        assertEquals(listOf(0.8f, 0.8f), peaks)
    }

    @Test
    fun `given file name with extension and underscores when deriving name then readable name is returned`() {
        val fileName = "/sounds/kick_01.wav"

        val name = nameFromFileName(fileName)

        assertEquals("kick 01", name)
    }

    @Test
    fun `given file name with only extension when deriving name then null is returned`() {
        val fileName = ".wav"

        val name = nameFromFileName(fileName)

        assertEquals(null, name)
    }
}
