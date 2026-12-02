package com.vsevolodganin.clicktrack.utils.media

import android.media.AudioFormat
import android.media.MediaFormat
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.Test
import org.robolectric.annotation.Config

class MediaFormatExtensionsTest : PlatformTest() {
    @Test
    fun `given each pcm encoding when computing bytes per sample then encoding size is used`() {
        val encodings = listOf(
            AudioFormat.ENCODING_PCM_8BIT,
            AudioFormat.ENCODING_PCM_16BIT,
            AudioFormat.ENCODING_PCM_24BIT_PACKED,
            AudioFormat.ENCODING_PCM_32BIT,
            AudioFormat.ENCODING_PCM_FLOAT,
        )

        val sizes = encodings.map { format(pcmEncoding = it).bytesPerSample() }

        assertEquals(listOf(1, 2, 3, 4, 4), sizes)
    }

    @Test
    fun `given format without pcm encoding when reading encoding then 16 bit is assumed`() {
        val format = format(pcmEncoding = null)

        val encoding = format.pcmEncoding()

        assertEquals(AudioFormat.ENCODING_PCM_16BIT, encoding)
    }

    @Test
    @Config(sdk = [23])
    fun `given old android when reading encoding then 16 bit is assumed`() {
        val format = format(pcmEncoding = AudioFormat.ENCODING_PCM_FLOAT)

        val encoding = format.pcmEncoding()

        assertEquals(AudioFormat.ENCODING_PCM_16BIT, encoding)
    }

    @Test
    fun `given unsupported encoding when computing bytes per sample then it fails`() {
        val format = format(pcmEncoding = AudioFormat.ENCODING_MP3)

        assertFailsWith<IllegalArgumentException> { format.bytesPerSample() }
    }

    @Test
    fun `given stereo 16 bit format when computing bytes per second then all parameters are applied`() {
        val format = format(pcmEncoding = AudioFormat.ENCODING_PCM_16BIT)

        val bytesPerSecond = format.bytesPerSecond()

        assertEquals(listOf(44100, 2, 44100 * 2 * 2), listOf(format.sampleRate(), format.channelCount(), bytesPerSecond))
    }

    private fun format(pcmEncoding: Int?) = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_RAW, 44100, 2).apply {
        if (pcmEncoding != null) setInteger(MediaFormat.KEY_PCM_ENCODING, pcmEncoding)
    }
}
