package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test

class PrimitiveAudioMonoRendererTest {
    private val strong = ClickSoundSource("strong")
    private val weak = ClickSoundSource("weak")
    private val stereo = ClickSoundSource("stereo")
    private val long = ClickSoundSource("long")
    private val provider = mockk<PrimitiveAudioProvider> {
        every { get(strong) } returns PrimitiveFloatAudioData(floatArrayOf(1f, 1f, 1f), sampleRate = SAMPLE_RATE, channelCount = 1)
        every { get(weak) } returns null
        every { get(long) } returns PrimitiveFloatAudioData(FloatArray(8) { 1f }, sampleRate = SAMPLE_RATE, channelCount = 1)
        every { get(stereo) } returns PrimitiveFloatAudioData(floatArrayOf(1f, 0f, 1f, 0f), sampleRate = SAMPLE_RATE, channelCount = 2)
    }
    private val sounds = SoundSourceProvider(MutableStateFlow(ClickSounds(strong, weak)))
    private val renderer = PrimitiveAudioMonoRenderer(SAMPLE_RATE, provider)

    @Test
    fun `given sound with lower volume when rendering then samples are scaled`() {
        val quiet = SoundSourceProvider(MutableStateFlow(ClickSounds(strong.copy(volume = 0.5f), null)))

        val samples = renderer.renderToMonoSamples(sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG)), quiet).toList()

        samples.take(3).forEach { assertEquals(0.5f, it, 1e-3f) }
    }

    @Test
    fun `given sound pitched an octave up when rendering then it plays in half the time`() {
        val pitched = SoundSourceProvider(MutableStateFlow(ClickSounds(long.copy(pitch = 12), null)))

        val samples = renderer.renderToMonoSamples(sequenceOf(PlayerEvent(2.seconds, ClickSoundType.STRONG)), pitched).toList()

        assertEquals(4, samples.count { abs(it) > 0.5f })
    }

    @Test
    fun `given same file with different settings when rendering then audio is loaded once`() {
        val events = sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG), PlayerEvent(1.seconds, ClickSoundType.WEAK))
        val reused = SoundSourceProvider(MutableStateFlow(ClickSounds(strong, strong.copy(volume = 0.6f))))

        val _ = renderer.renderToMonoSamples(events, reused).toList()

        verify(exactly = 1) { provider.get(strong) }
    }

    @Test
    fun `given sound shorter than event when rendering then sound is followed by silence`() {
        val events = sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG))

        val samples = renderer.renderToMonoSamples(events, sounds).toList()

        assertEquals(10, samples.size)
        samples.take(3).forEach { assertEquals(1f, it, 1e-3f) }
        assertEquals(List(7) { 0f }, samples.drop(3))
    }

    @Test
    fun `given sound longer than event when rendering then sound is cut`() {
        val events = sequenceOf(PlayerEvent(0.2.seconds, ClickSoundType.STRONG))

        val samples = renderer.renderToMonoSamples(events, sounds).toList()

        assertEquals(2, samples.size)
    }

    @Test
    fun `given delay and unavailable sound when rendering then silence is produced`() {
        val events = sequenceOf(PlayerEvent(0.5.seconds, null), PlayerEvent(0.5.seconds, ClickSoundType.WEAK))

        val samples = renderer.renderToMonoSamples(events, sounds).toList()

        assertEquals(List(10) { 0f }, samples)
    }

    @Test
    fun `given no sound sources when rendering then silence is produced`() {
        val noSounds = SoundSourceProvider(MutableStateFlow(null))

        val samples = renderer.renderToMonoSamples(sequenceOf(PlayerEvent(0.5.seconds, ClickSoundType.STRONG)), noSounds).toList()

        assertEquals(List(5) { 0f }, samples)
    }

    @Test
    fun `given stereo sound when rendering then channels are averaged`() {
        val stereoSounds = SoundSourceProvider(MutableStateFlow(ClickSounds(stereo, null)))

        val samples = renderer.renderToMonoSamples(sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG)), stereoSounds).toList()

        samples.take(2).forEach { assertEquals(0.5f, it, 1e-3f) }
        assertEquals(List(8) { 0f }, samples.drop(2))
    }

    @Test
    fun `given stereo sound when rendering then event keeps its duration`() {
        val stereoSounds = SoundSourceProvider(MutableStateFlow(ClickSounds(stereo, null)))

        val samples = renderer.renderToMonoSamples(sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG)), stereoSounds).toList()

        assertEquals(10, samples.size)
    }

    @Test
    fun `given same sound played twice when rendering then audio is prepared once`() {
        val events = sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG), PlayerEvent(1.seconds, ClickSoundType.STRONG))

        val _ = renderer.renderToMonoSamples(events, sounds).toList()

        verify(exactly = 1) { provider.get(strong) }
    }

    private companion object {
        const val SAMPLE_RATE = 10
    }
}
