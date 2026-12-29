package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.player.loop
import com.vsevolodganin.clicktrack.player.startingAt
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import io.mockk.every
import io.mockk.mockk
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test

class PlaybackStreamTest {
    private val strong = ClickSoundSource("strong")
    private val provider = mockk<PrimitiveAudioProvider> {
        every { get(strong) } returns PrimitiveFloatAudioData(FloatArray(4) { 1f }, sampleRate = SAMPLE_RATE, channelCount = 1)
    }
    private val sounds = SoundSourceProvider(MutableStateFlow(ClickSounds(strong, null)))
    private val renderer = PrimitiveAudioMonoRenderer(SAMPLE_RATE, provider)
    private val beats = sequenceOf(PlayerEvent(1.seconds, ClickSoundType.STRONG), PlayerEvent(1.seconds, ClickSoundType.STRONG))

    @Test
    fun `given events when rendering in blocks then samples equal the whole rendering`() {
        val stream = stream(beats)

        val samples = generateSequence { stream.render(3) }.flatMap { it.samples.asList() }.toList()

        assertEquals(renderer.renderToMonoSamples(beats, sounds).toList(), samples)
    }

    @Test
    fun `given ended events when rendering then nothing is returned`() {
        val stream = stream(beats)
        stream.render(20)

        val block = stream.render(1)

        assertNull(block)
    }

    @Test
    fun `given partly rendered event when reading position then it is where the next frame plays`() {
        val stream = stream(beats)

        stream.render(13)

        assertEquals(1300.milliseconds, stream.position)
    }

    @Test
    fun `given looped events when rendering past the end then iteration start is marked and position wraps`() {
        val stream = stream(beats.loop(true).startingAt(1500.milliseconds), startingAt = 1500.milliseconds)

        val block = stream.render(8)!!

        assertEquals(listOf(5), block.jumps.map { it.frame })
        assertEquals(300.milliseconds, stream.position)
    }

    @Test
    fun `given count in when rendering through it then position is negative until the first iteration`() {
        val stream = stream((beats + beats).loop(true), startingAt = (-2).seconds)

        stream.render(15)

        assertEquals((-500).milliseconds, stream.position)
    }

    @Test
    fun `given events when rendering then frames of every click are listed`() {
        val stream = stream(beats)

        val block = stream.render(20)!!

        assertEquals(listOf(0..3, 10..13), block.clicks)
    }

    @Test
    fun `given sound longer than event when rendering then click ends with the event`() {
        val stream = stream(sequenceOf(PlayerEvent(200.milliseconds, ClickSoundType.STRONG)))

        val block = stream.render(20)!!

        assertEquals(listOf(0..1), block.clicks)
    }

    @Test
    fun `given click left to the previous track when rendering then only that click is silent`() {
        val stream = stream(beats.loop(true).startingAt(800.milliseconds), 800.milliseconds, skippedClickStart = 1..3)

        val block = stream.render(20)!!

        assertEquals(2, stream.skippedClickFrame)
        assertEquals(listOf(12..15), block.clicks)
    }

    @Test
    fun `given looped section when rendering past its end then position returns to its start`() {
        val stream = stream(beats.loop(true), startingAt = 10.seconds, segments = PlaybackSegment(10.seconds..<12.seconds).repeated())

        val block = stream.render(23)!!

        assertEquals(listOf(20), block.jumps.map { it.frame })
        assertEquals(10300.milliseconds, stream.position)
    }

    @Test
    fun `given segments of different places when rendering then position follows them`() {
        val first = PlaybackSegment(Duration.ZERO..<1.seconds)
        val second = PlaybackSegment(5.seconds..<6.seconds, heldCueIndex = 3)
        val stream = stream(beats, segments = sequenceOf(first, second))

        val block = stream.render(14)!!

        assertEquals(listOf(second), block.jumps.map { it.to })
        assertEquals(5400.milliseconds, stream.position)
    }

    private fun stream(
        events: Sequence<PlayerEvent>,
        startingAt: Duration = Duration.ZERO,
        skippedClickStart: IntRange = IntRange.EMPTY,
        segments: Sequence<PlaybackSegment> = PlaybackSegment(Duration.ZERO..<2.seconds).repeated(),
    ) = PlaybackStream(events, sounds, renderer, SAMPLE_RATE, startingAt, segments, skippedClickStart)

    private companion object {
        const val SAMPLE_RATE = 10
    }
}
