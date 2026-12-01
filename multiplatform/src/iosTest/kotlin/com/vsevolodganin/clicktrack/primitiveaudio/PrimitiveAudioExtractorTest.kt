package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.soundlibrary.UserSoundFiles
import com.vsevolodganin.clicktrack.testutil.RecordingLogger
import com.vsevolodganin.clicktrack.testutil.temporaryFileUrl
import com.vsevolodganin.clicktrack.testutil.writeTemporaryFile
import com.vsevolodganin.clicktrack.testutil.writeTemporaryWav
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PrimitiveAudioExtractorTest {
    private val logger = RecordingLogger()
    private val extractor = PrimitiveAudioExtractor(UserSoundFiles(), logger)

    @Test
    fun `given mono wav when extracting then float pcm with source format is returned`() {
        val uri = writeTemporaryWav(
            "click.wav",
            ShortArray(100) {
                if (it % 2 ==
                    0
                ) {
                    16384
                } else {
                    -16384
                }
            },
            sampleRate = 8000,
            channelCount = 1,
        ).absoluteString!!

        val data = assertNotNull(extractor.extract(uri, maxSeconds = 2))

        assertEquals(PrimitiveAudioData.Encoding.PCM_FLOAT_32BIT_LITTLE_ENDIAN, data.encoding)
        assertEquals(8000 to 1, data.sampleRate to data.channelCount)
        val samples = PrimitiveFloatAudioData.from(data).samples
        assertEquals(100, samples.size)
        assertEquals(0.5f, samples[0], 1e-3f)
        assertEquals(-0.5f, samples[1], 1e-3f)
    }

    @Test
    fun `given wav longer than limit when extracting then samples are truncated`() {
        val uri = writeTemporaryWav("long.wav", ShortArray(3000 * 2), sampleRate = 1000, channelCount = 2).absoluteString!!

        val data = assertNotNull(extractor.extract(uri, maxSeconds = 1))

        assertEquals(2000, data.samplesNumber)
    }

    @Test
    fun `given file without audio when extracting then error is logged`() {
        val uri = writeTemporaryFile("broken.wav", byteArrayOf(1, 2, 3)).absoluteString!!

        val data = extractor.extract(uri, maxSeconds = 1)

        assertNull(data)
        assertTrue(logger.messages.isNotEmpty())
    }

    @Test
    fun `given missing file when extracting then nothing is returned`() {
        val uri = temporaryFileUrl("missing.wav").absoluteString!!

        val data = extractor.extract(uri, maxSeconds = 1)

        assertNull(data)
    }
}
