package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

internal class AudioOutput(private val sink: AudioSink, private val logger: Logger) {
    private var stream: PlaybackStream? = null
    private var iterationDuration = Duration.ZERO
    private var unwrittenSamples = FloatArray(0)
    private var framesWritten = 0
    private var endFrame: Int? = null
    private var silenceFrame = 0
    private val clicks = ArrayDeque<IntRange>()
    private val iterationStarts = ArrayDeque<Int>()

    val startsWithClick: Boolean get() = clicks.firstOrNull()?.let { it.first < CLICK_START_TOLERANCE_FRAMES } == true

    val isStarted: Boolean get() = sink.headFrame >= 0

    val swapDelayFrames: Int get() = sink.swapDelayFrames

    val isEnded: Boolean get() = endFrame?.let { framesUntil(it) <= -sink.outputLatencyFrames } == true

    fun load(stream: PlaybackStream, iterationDuration: Duration) {
        this.stream = stream
        this.iterationDuration = iterationDuration
        fill(maxFrames = sink.firstFillFrames)
    }

    fun start(delayFrames: Int) = sink.play(delayFrames)

    fun stop() {
        sink.stop()
        stream = null
        unwrittenSamples = FloatArray(0)
        framesWritten = 0
        endFrame = null
        clicks.clear()
        iterationStarts.clear()
    }

    fun fill(maxFrames: Int? = null): Boolean {
        while (maxFrames == null || framesWritten < maxFrames) {
            if (unwrittenSamples.isEmpty()) unwrittenSamples = nextSamples()
            val result = sink.write(unwrittenSamples)
            if (result < 0) {
                logger.logError(TAG, "Got unexpected result: $result")
                return false
            }
            framesWritten += result
            val isFull = result < unwrittenSamples.size
            unwrittenSamples = unwrittenSamples.copyOfRange(result, unwrittenSamples.size)
            if (isFull) return true
        }
        return true
    }

    fun positionAtSwap(): Duration? {
        val position = stream?.position ?: return null
        val framesAhead = framesUntil(endFrame ?: (framesWritten + unwrittenSamples.size)) - swapDelayFrames
        val heard = position - convertFramesNumberToDuration(framesAhead.coerceAtLeast(0), SAMPLE_RATE)
        val remainder = (heard.inWholeNanoseconds % iterationDuration.inWholeNanoseconds)
        return if (heard.isNegative()) iterationDuration + remainder.nanoseconds else heard
    }

    fun framesToImminentClick(delayFrames: Int): Int? {
        val swapFrame = sink.headFrame + delayFrames
        return clicks.firstOrNull { it.first >= swapFrame }?.let { it.first - swapFrame }?.takeIf { it < IMMINENT_CLICK_FRAMES }
    }

    fun framesToKeptClick(delayFrames: Int): Int? =
        framesToImminentClick(delayFrames)?.takeIf { it + delayFrames < framesUntil(silenceFrame) }

    fun silenceAfter(delayFrames: Int): Boolean {
        silenceFrame = sink.headFrame + delayFrames
        return delayFrames > 0
    }

    fun letClickFinish(delayFrames: Int, includeImminent: Boolean): Boolean {
        val frame = sink.headFrame + delayFrames + if (includeImminent) IMMINENT_CLICK_FRAMES else 0
        while (clicks.isNotEmpty() && framesUntil(clicks.first().last) < 0) clicks.removeFirst()
        val index = clicks.indexOfLast { it.first < frame }
        val click = clicks.getOrNull(index) ?: return false
        val nextClickStart = clicks.getOrNull(index + 1)?.first
        silenceFrame = if (nextClickStart == null) click.last else minOf(click.last, nextClickStart - NEXT_CLICK_MARGIN_FRAMES)
        return framesUntil(silenceFrame) > 0
    }

    fun timeUntilSilenced(): Duration = timeUntil(silenceFrame)

    fun timeUntilStarted(): Duration = timeUntil(0).coerceAtLeast(MIN_CHECK_INTERVAL)

    fun timeUntilNextIteration(): Duration =
        iterationStarts.firstOrNull()?.let { timeUntil(it).coerceAtLeast(MIN_CHECK_INTERVAL) } ?: Duration.INFINITE

    fun reportIterations(reportProgress: (Duration) -> Unit) {
        while (true) {
            val framesLeft = framesUntil(iterationStarts.firstOrNull() ?: return)
            if (framesLeft > 0) return
            iterationStarts.removeFirst()
            reportProgress(convertFramesNumberToDuration(-framesLeft, SAMPLE_RATE))
        }
    }

    private fun nextSamples(): FloatArray {
        val block = stream?.takeIf { endFrame == null }?.render(sink.blockFrames)
        if (block == null) {
            if (endFrame == null) endFrame = framesWritten
            return FloatArray(sink.blockFrames)
        }
        while (clicks.isNotEmpty() && framesUntil(clicks.first().last) < 0) clicks.removeFirst()
        block.clicks.forEach { clicks += framesWritten + it.first..framesWritten + it.last }
        block.iterationStarts.forEach { iterationStarts += framesWritten + it }
        return block.samples
    }

    private fun framesUntil(frame: Int): Int = frame - sink.headFrame

    private fun timeUntil(frame: Int): Duration =
        convertFramesNumberToDuration(framesUntil(frame).coerceAtLeast(0), SAMPLE_RATE)

    private companion object {
        const val SAMPLE_RATE = AudioSwitcher.SAMPLE_RATE
        const val TAG = "AudioOutput"
        const val CLICK_START_TOLERANCE_FRAMES = SAMPLE_RATE / 500
        const val IMMINENT_CLICK_FRAMES = SAMPLE_RATE / 20
        const val NEXT_CLICK_MARGIN_FRAMES = SAMPLE_RATE * 3 / 100
        val MIN_CHECK_INTERVAL = 10.milliseconds
    }
}
