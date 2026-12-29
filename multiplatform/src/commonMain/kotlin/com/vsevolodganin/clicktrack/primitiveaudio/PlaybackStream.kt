package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class PlaybackStream(
    playerEvents: Sequence<PlayerEvent>,
    private val soundSourceProvider: SoundSourceProvider,
    private val renderer: PrimitiveAudioMonoRenderer,
    private val sampleRate: Int,
    private val startingAt: Duration,
    private val iteration: OpenEndRange<Duration>,
    private val skippedClickStart: IntRange = IntRange.EMPTY,
) {
    class Block(val samples: FloatArray, val iterationStarts: List<Int>, val clicks: List<IntRange>)

    private val events = playerEvents.iterator()

    private var framesRendered = 0

    var skippedClickFrame: Int? = null
        private set

    private var iterationsFinished = 0
    private var eventStart = startingAt
    private var eventDuration = Duration.ZERO
    private var eventFrames = 0
    private var eventFrame = 0
    private var eventSamples = SILENCE

    val position: Duration
        get() = if (eventFrames == 0) eventStart else eventStart + eventDuration * (eventFrame.toDouble() / eventFrames)

    fun countInPositionAt(timeAhead: Duration): Duration? =
        (position + iteration.endExclusive * iterationsFinished - timeAhead).takeIf { startingAt.isNegative() && it.isNegative() }

    fun render(maxFrames: Int): Block? {
        val samples = FloatArray(maxFrames)
        val iterationStarts = mutableListOf<Int>()
        val clicks = mutableListOf<IntRange>()
        var size = 0

        while (size < maxFrames) {
            if (eventFrame == eventFrames) {
                if (!events.hasNext()) break
                if (startNextEvent()) iterationStarts += size
                val clickFrames = minOf(eventFrames, eventSamples.size)
                if (clickFrames > 0) clicks += size until size + clickFrames
                continue
            }

            val count = minOf(maxFrames - size, eventFrames - eventFrame)
            val soundEnd = minOf(eventFrame + count, eventSamples.size)
            if (eventFrame < soundEnd) {
                eventSamples.copyInto(samples, size, eventFrame, soundEnd)
            }
            eventFrame += count
            framesRendered += count
            size += count
        }

        return if (size == 0) null else Block(samples.copyOf(size), iterationStarts, clicks)
    }

    private fun startNextEvent(): Boolean {
        val event = events.next()
        eventStart += eventDuration
        val isIterationStart = eventStart + ITERATION_END_TOLERANCE >= iteration.endExclusive
        if (isIterationStart) {
            eventStart = iteration.start
            iterationsFinished += 1
        }
        eventDuration = event.duration
        eventFrames = convertDurationToFramesNumber(event.duration, sampleRate)
        eventFrame = 0
        eventSamples = event.soundType
            ?.let(soundSourceProvider::provide)
            ?.let(renderer::monoSamples)
            ?: SILENCE
        if (skippedClickFrame == null && eventSamples.isNotEmpty() && framesRendered in skippedClickStart) {
            skippedClickFrame = framesRendered
            eventSamples = SILENCE
        }
        return isIterationStart
    }

    private companion object {
        val SILENCE = FloatArray(0)
        val ITERATION_END_TOLERANCE = 1.milliseconds
    }
}
