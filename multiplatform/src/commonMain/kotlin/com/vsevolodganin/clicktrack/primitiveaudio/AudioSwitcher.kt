package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay

internal class AudioSwitcher(
    sinks: List<Lazy<AudioSink>>,
    private val renderer: PrimitiveAudioMonoRenderer,
    logger: Logger,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private val outputs = sinks.map { sink -> lazy { AudioOutput(sink.value, logger) } }
    private var current: AudioOutput? = null
    private val ringing = ArrayDeque<AudioOutput>()
    private var swapPositionReadAt: TimeMark? = null

    suspend fun play(
        startingAt: Duration,
        segments: Sequence<PlaybackSegment>,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (PlayedPosition) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val output = outputs.first { it.value !== current && it.value !in ringing }.value
        val readAt = swapPositionReadAt
        swapPositionReadAt = null
        fun swapDelay() =
            readAt?.let { output.swapDelayFrames - convertDurationToFramesNumber(it.elapsedNow(), SAMPLE_RATE) }?.coerceAtLeast(0) ?: 0
        silenceFinishedClicks()
        val sharedClick = if (readAt == null) null else current?.clickAtSwap(swapDelay())
        val stream = PlaybackStream(
            playerEvents = playerEvents,
            soundSourceProvider = soundSourceProvider,
            renderer = renderer,
            sampleRate = SAMPLE_RATE,
            startingAt = startingAt,
            segments = segments,
            skippedClickStart = sharedClick?.expectedStart ?: IntRange.EMPTY,
        )
        output.load(stream)
        replaceCurrentWith(output, swapDelay(), readAt != null, sharedClick.takeIf { stream.skippedClickFrame != null })
        var isStartReported = output.isStarted
        if (isStartReported) reportProgress(PlayedPosition(startingAt, segments.first()))
        if (!output.fill()) return

        while (!output.isEnded) {
            val checks = ringing.map { it.timeUntilSilenced() } + output.timeUntilNextJump() + REFILL_INTERVAL
            delay(if (isStartReported) checks.min() else minOf(checks.min(), output.timeUntilStarted()))
            silenceFinishedClicks()
            if (!isStartReported && output.isStarted) {
                isStartReported = true
                reportProgress(PlayedPosition(startingAt, segments.first()))
            }
            output.reportJumps(reportProgress)
            if (!output.fill()) return
        }
    }

    private fun replaceCurrentWith(next: AudioOutput, delayFrames: Int, isContinued: Boolean, sharedClick: AudioOutput.SharedClick?) {
        val previous = current
        val isPreviousKept = previous != null &&
            if (next.startsWithClick) previous.silenceAfter(delayFrames) else previous.letClickFinish(delayFrames, isContinued, sharedClick)
        val isSwapImmediate = delayFrames == 0
        if (!isPreviousKept && isSwapImmediate) previous?.stop()
        next.start(delayFrames)
        if (!isPreviousKept && !isSwapImmediate) previous?.stop()
        if (previous != null && isPreviousKept) {
            if (ringing.size == outputs.size - 2) ringing.removeFirst().stop()
            ringing += previous
        }
        current = next
    }

    private fun silenceFinishedClicks() {
        val finished = ringing.filter { it.timeUntilSilenced() == Duration.ZERO }
        finished.forEach(AudioOutput::stop)
        ringing -= finished
    }

    fun playingPosition(): Duration? = current?.positionAtSwap()?.also { swapPositionReadAt = timeSource.markNow() }

    fun stop() {
        current?.stop()
        current = null
        ringing.forEach(AudioOutput::stop)
        ringing.clear()
        swapPositionReadAt = null
    }

    companion object {
        const val SAMPLE_RATE = 44100
        private val REFILL_INTERVAL = 500.milliseconds
    }
}
