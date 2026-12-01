package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import io.mockk.every
import io.mockk.mockk
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PrimitiveAudioProviderTest {
    private val extractor = mockk<PrimitiveAudioExtractor>()
    private val provider = PrimitiveAudioProvider(extractor)

    @Test
    fun `given extractable source when getting audio then it is converted to float`() {
        every { extractor.extract("valid", 2) } returns PrimitiveAudioData(
            bytes = byteArrayOf(0, 0x40),
            encoding = PrimitiveAudioData.Encoding.PCM_SIGNED_16BIT_LITTLE_ENDIAN,
            sampleRate = 44100,
            channelCount = 1,
        )

        val data = assertNotNull(provider.get(ClickSoundSource("valid")))

        assertContentEquals(floatArrayOf(0.5f), data.samples)
        assertEquals(44100 to 1, data.sampleRate to data.channelCount)
    }

    @Test
    fun `given non extractable source when getting audio then null is returned`() {
        every { extractor.extract("invalid", 2) } returns null

        val data = provider.get(ClickSoundSource("invalid"))

        assertNull(data)
    }
}
