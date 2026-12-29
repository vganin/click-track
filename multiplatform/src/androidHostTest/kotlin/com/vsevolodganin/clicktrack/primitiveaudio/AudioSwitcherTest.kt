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
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.AbstractLongTimeSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AudioSwitcherTest {
    private val source = ClickSoundSource("long")
    private val sounds = SoundSourceProvider(MutableStateFlow(ClickSounds(source, source)))

    @Test
    fun `given immediate swaps when changing tempo quickly then every click is heard once and to its end`() {
        val problems = findProblems(Setup(sinkCount = 3, swapDelayFrames = 0, soundLength = 300.milliseconds, allowedGap = 5.milliseconds))

        assertEquals(emptyList(), problems)
    }

    @Test
    fun `given planned swaps when changing tempo quickly then every click is heard once and to its end`() {
        val problems =
            findProblems(Setup(sinkCount = 6, swapDelayFrames = 2867, soundLength = 300.milliseconds, allowedGap = 5.milliseconds))

        assertEquals(emptyList(), problems)
    }

    @Test
    fun `given planned swaps on a busy device when changing tempo quickly then no click is lost`() {
        val setup = Setup(
            sinkCount = 6,
            swapDelayFrames = 2867,
            soundLength = 300.milliseconds,
            allowedGap = 5.milliseconds,
            writesPerStall = 20,
        )

        val problems = findProblems(setup)

        assertEquals(emptyList(), problems)
    }

    @Test
    fun `given immediate swaps when sounds last until the next click then only the very end can be cut`() {
        val problems = findProblems(Setup(sinkCount = 3, swapDelayFrames = 0, soundLength = 600.milliseconds, allowedGap = 80.milliseconds))

        assertEquals(emptyList(), problems)
    }

    @Test
    fun `given planned swaps when sounds last until the next click then only the very end can be cut`() {
        val problems =
            findProblems(Setup(sinkCount = 6, swapDelayFrames = 2867, soundLength = 600.milliseconds, allowedGap = 80.milliseconds))

        assertEquals(emptyList(), problems)
    }

    @Test
    fun `given repeated segment when reading position then it is where the sound is in the segment before the jump`() = runTest {
        val mixer =
            FakeMixer(Random(0), Setup(sinkCount = 3, swapDelayFrames = 0, soundLength = 30.milliseconds, allowedGap = 5.milliseconds))
        mixer.scope = this
        val provider = mockk<PrimitiveAudioProvider> {
            every { get(source) } returns PrimitiveFloatAudioData(FloatArray(100) { 1f }, AudioSwitcher.SAMPLE_RATE, channelCount = 1)
        }
        val switcher = AudioSwitcher(
            sinks = List(3) { lazyOf(mixer.Sink()) },
            renderer = PrimitiveAudioMonoRenderer(AudioSwitcher.SAMPLE_RATE, provider),
            logger = mockk(relaxed = true),
            timeSource = mixer.timeSource,
        )
        val lead = PlaybackSegment(Duration.ZERO..<4.seconds)
        val vamp = PlaybackSegment(3.seconds..<4.seconds, heldCueIndex = 3)
        val reported = mutableListOf<PlayedPosition>()
        val job = launch {
            switcher.play(
                startingAt = 2.seconds,
                segments = sequenceOf(lead) + vamp.repeated(),
                playerEvents = sequence { while (true) yield(PlayerEvent(1.seconds, ClickSoundType.STRONG)) },
                reportProgress = { reported += it },
                soundSourceProvider = sounds,
            )
        }

        val positions = List(3) {
            delay(1500)
            switcher.playingPosition()!!
        }

        job.cancelAndJoin()
        val expectedPositions = listOf(3.5.seconds, 3.seconds, 3.5.seconds)
        assertTrue(positions.zip(expectedPositions).all { (actual, expected) -> (actual - expected).absoluteValue < 50.milliseconds })
        assertEquals(listOf(null, 3, 3), reported.take(3).map { it.segment.heldCueIndex })
        assertEquals(listOf(2L, 3L, 3L), reported.take(3).map { it.position.inWholeSeconds })
    }

    @Test
    fun `given count in when reading position then it is negative until the first segment starts`() = runTest {
        val mixer =
            FakeMixer(Random(0), Setup(sinkCount = 3, swapDelayFrames = 0, soundLength = 30.milliseconds, allowedGap = 5.milliseconds))
        mixer.scope = this
        val provider = mockk<PrimitiveAudioProvider> {
            every { get(source) } returns PrimitiveFloatAudioData(FloatArray(100) { 1f }, AudioSwitcher.SAMPLE_RATE, channelCount = 1)
        }
        val switcher = AudioSwitcher(
            sinks = List(3) { lazyOf(mixer.Sink()) },
            renderer = PrimitiveAudioMonoRenderer(AudioSwitcher.SAMPLE_RATE, provider),
            logger = mockk(relaxed = true),
            timeSource = mixer.timeSource,
        )
        val job = launch {
            switcher.play(
                startingAt = (-2).seconds,
                segments = PlaybackSegment(Duration.ZERO..<100.milliseconds).repeated(),
                playerEvents = sequence {
                    repeat(2) { yield(PlayerEvent(1.seconds, ClickSoundType.STRONG)) }
                    while (true) yield(PlayerEvent(100.milliseconds, ClickSoundType.STRONG))
                },
                reportProgress = {},
                soundSourceProvider = sounds,
            )
        }

        val positions = List(2) {
            delay(1500)
            switcher.playingPosition()!!
        }

        job.cancelAndJoin()
        assertTrue((positions[0] - (-500).milliseconds).absoluteValue < 50.milliseconds)
        assertTrue(positions[1] in Duration.ZERO..<101.milliseconds)
    }

    private fun findProblems(setup: Setup) = (0 until 20).flatMap { seed -> simulate(seed, setup).map { "seed $seed: $it" } }

    private fun simulate(seed: Int, setup: Setup): List<String> {
        val random = Random(seed)
        val mixer = FakeMixer(random, setup)
        val provider = mockk<PrimitiveAudioProvider> {
            every { get(source) } returns PrimitiveFloatAudioData(
                FloatArray(setup.soundFrames) { if (it < ATTACK_FRAMES) 1f else TAIL_LEVEL },
                sampleRate = AudioSwitcher.SAMPLE_RATE,
                channelCount = 1,
            )
        }
        runTest {
            mixer.scope = this
            val renderer = PrimitiveAudioMonoRenderer(AudioSwitcher.SAMPLE_RATE, provider)
            val switcher = AudioSwitcher(
                sinks = List(setup.sinkCount) { lazyOf(mixer.Sink()) },
                renderer = renderer,
                logger = mockk(relaxed = true),
                timeSource = mixer.timeSource,
            )
            var bpm = 120
            var barDuration = barDuration(bpm)
            var job = launch { switcher.playFrom(Duration.ZERO, bpm) }
            delay(1000)
            repeat(80) {
                job.cancelAndJoin()
                bpm = (bpm + random.nextInt(-2, 4)).coerceIn(100, 160)
                val nextBpm = bpm
                val previousDuration = barDuration
                job = launch {
                    renderer.prepare(sounds)
                    val position = switcher.playingPosition()!!
                    switcher.playFrom(barDuration(nextBpm) * (position / previousDuration), nextBpm)
                }
                barDuration = barDuration(nextBpm)
                delay(random.nextLong(8, 60))
            }
            delay(1000)
            job.cancelAndJoin()
            mixer.mixUntilNow()
        }
        return mixer.findProblems()
    }

    private suspend fun AudioSwitcher.playFrom(position: Duration, bpm: Int) = play(
        startingAt = position,
        segments = PlaybackSegment(Duration.ZERO..<barDuration(bpm)).repeated(),
        playerEvents = List(4) { PlayerEvent(1.minutes / bpm, ClickSoundType.STRONG) }.asSequence().loop(true).startingAt(position),
        reportProgress = {},
        soundSourceProvider = sounds,
    )

    private fun barDuration(bpm: Int) = 1.minutes / bpm * 4

    private class Setup(
        val sinkCount: Int,
        val swapDelayFrames: Int,
        soundLength: Duration,
        allowedGap: Duration,
        val writesPerStall: Int = 300,
    ) {
        val soundFrames = convertDurationToFramesNumber(soundLength, AudioSwitcher.SAMPLE_RATE)
        val allowedGapFrames = convertDurationToFramesNumber(allowedGap, AudioSwitcher.SAMPLE_RATE)
    }

    private class FakeMixer(private val random: Random, private val setup: Setup) {
        lateinit var scope: TestScope
        private val sinks = mutableListOf<Sink>()
        private val output = mutableListOf<Float>()
        private var busyFrames = 0
        private val currentFrame get() = (scope.currentTime * AudioSwitcher.SAMPLE_RATE / 1000).toInt() + busyFrames
        val timeSource = object : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
            override fun read() = convertFramesNumberToDuration(currentFrame, AudioSwitcher.SAMPLE_RATE).inWholeNanoseconds
        }

        inner class Sink : AudioSink {
            private val queue = ArrayDeque<Float>()
            private var isPlaying = false
            private var isFading = false
            private var head = 0
            private var startFrame = 0
            private var fadingSamples = FloatArray(0)

            init {
                sinks += this
            }

            override val blockFrames = 441
            override val firstFillFrames = 4410
            override val outputLatencyFrames = 0
            override val swapDelayFrames = setup.swapDelayFrames
            override val headFrame: Int
                get() {
                    mixUntilNow()
                    return if (isPlaying && startFrame > 0) output.size - startFrame.coerceAtLeast(output.size) + head else head
                }

            override fun write(samples: FloatArray): Int {
                mixUntilNow()
                val count = minOf(samples.size, CAPACITY - queue.size)
                repeat(count) { queue += samples[it] }
                if (random.nextInt(setup.writesPerStall) == 0) busyFrames += random.nextInt(400)
                return count
            }

            override fun play(delayFrames: Int) {
                mixUntilNow()
                isPlaying = true
                startFrame = if (delayFrames == 0) 0 else output.size + delayFrames
            }

            override fun stop() {
                mixUntilNow()
                if (isPlaying) {
                    fadingSamples = FloatArray(minOf(PERIOD, queue.size)) { queue[it] * (1 - it.toFloat() / PERIOD) }
                    isFading = true
                }
                isPlaying = false
                queue.clear()
                head = 0
            }

            fun mixInto(period: FloatArray) {
                if (isFading) {
                    fadingSamples.forEachIndexed { index, sample -> period[index] += sample }
                    isFading = false
                }
                if (isPlaying) {
                    val offset = (startFrame - output.size).coerceIn(0, PERIOD)
                    repeat(minOf(PERIOD - offset, queue.size)) { period[offset + it] += queue.removeFirst() }
                    head += PERIOD - offset
                }
            }
        }

        fun mixUntilNow() {
            while (output.size + PERIOD <= currentFrame) {
                val period = FloatArray(PERIOD)
                sinks.forEach { it.mixInto(period) }
                output += period.asList()
            }
        }

        fun findProblems(): List<String> {
            val problems = mutableListOf<String>()
            val attacks = mutableListOf<Int>()
            var frame = 0
            while (frame < output.size) {
                if (output[frame] > ATTACK_THRESHOLD) {
                    attacks += frame
                    frame += ATTACK_FRAMES
                } else {
                    frame += 1
                }
            }
            attacks.zipWithNext().forEach { (attack, next) ->
                val interval = (next - attack) * 1000 / AudioSwitcher.SAMPLE_RATE
                if (interval < 340) problems += "clicks at ${attack.toMillis()} and ${next.toMillis()} ms are too close"
                if (interval > 660) problems += "click is missing between ${attack.toMillis()} and ${next.toMillis()} ms"
                val soundEnd = minOf(attack + setup.soundFrames, next - setup.allowedGapFrames) - PERIOD
                val silence = (attack until soundEnd).firstOrNull { output[it] < TAIL_LEVEL / 2 }
                if (silence != null) problems += "click at ${attack.toMillis()} ms is cut after ${(silence - attack).toMillis()} ms"
            }
            return problems
        }

        private fun Int.toMillis() = this * 1000L / AudioSwitcher.SAMPLE_RATE
    }

    private companion object {
        const val ATTACK_FRAMES = 100
        const val TAIL_LEVEL = 0.2f
        const val ATTACK_THRESHOLD = 0.5f
        const val PERIOD = 882
        const val CAPACITY = AudioSwitcher.SAMPLE_RATE
    }
}
