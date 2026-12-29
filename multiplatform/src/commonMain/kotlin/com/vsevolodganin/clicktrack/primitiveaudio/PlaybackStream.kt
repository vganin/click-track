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
    startingAt: Duration,
    segments: Sequence<PlaybackSegment>,
    private val skippedClickStart: IntRange = IntRange.EMPTY,
) {
    class Block(val samples: FloatArray, val jumps: List<Jump>, val clicks: List<IntRange>)

    class Jump(val frame: Int, val from: PlaybackSegment, val to: PlaybackSegment)

    private val events = playerEvents.iterator()
    private val segments = segments.iterator()
    private var segment = this.segments.next()

    private var framesRendered = 0

    var skippedClickFrame: Int? = null
        private set

    private var eventStart = startingAt
    private var eventDuration = Duration.ZERO
    private var eventFrames = 0
    private var eventFrame = 0
    private var eventSamples = SILENCE

    val position: Duration
        get() = if (eventFrames == 0) eventStart else eventStart + eventDuration * (eventFrame.toDouble() / eventFrames)

    fun render(maxFrames: Int): Block? {
        val samples = FloatArray(maxFrames)
        val jumps = mutableListOf<Jump>()
        val clicks = mutableListOf<IntRange>()
        var size = 0

        while (size < maxFrames) {
            if (eventFrame == eventFrames) {
                if (!events.hasNext()) break
                jumpToNextSegment()?.let { jumps += Jump(size, it, segment) }
                startNextEvent()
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

        return if (size == 0) null else Block(samples.copyOf(size), jumps, clicks)
    }

    private fun jumpToNextSegment(): PlaybackSegment? {
        eventStart += eventDuration
        eventDuration = Duration.ZERO
        val endedSegment = segment
        if (eventStart + SEGMENT_END_TOLERANCE < endedSegment.range.endExclusive || !segments.hasNext()) return null
        segment = segments.next()
        eventStart = segment.range.start
        return endedSegment
    }

    private fun startNextEvent() {
        val event = events.next()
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
    }

    private companion object {
        val SILENCE = FloatArray(0)
        val SEGMENT_END_TOLERANCE = 1.milliseconds
    }
}
