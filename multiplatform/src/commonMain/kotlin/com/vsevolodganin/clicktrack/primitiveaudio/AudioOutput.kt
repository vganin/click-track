package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

internal class AudioOutput(private val sink: AudioSink, private val logger: Logger) {
    private var stream: PlaybackStream? = null
    private var iteration = Duration.ZERO..<Duration.ZERO
    private var unwrittenSamples = FloatArray(0)
    private var framesWritten = 0
    private var endFrame: Int? = null
    private var silenceFrame = 0
    private var positionReadFrame = 0
    private val clicks = ArrayDeque<IntRange>()
    private val iterationStarts = ArrayDeque<Int>()

    val startsWithClick: Boolean get() = clicks.firstOrNull()?.let { it.first < CLICK_START_TOLERANCE_FRAMES } == true

    val isStarted: Boolean get() = sink.headFrame >= 0

    val swapDelayFrames: Int get() = sink.swapDelayFrames

    val isEnded: Boolean get() = endFrame?.let { framesUntil(it) <= -sink.outputLatencyFrames } == true

    fun load(stream: PlaybackStream, iteration: OpenEndRange<Duration>) {
        this.stream = stream
        this.iteration = iteration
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
        val stream = stream ?: return null
        positionReadFrame = sink.headFrame + swapDelayFrames
        val framesAhead = (endFrame ?: (framesWritten + unwrittenSamples.size)) - positionReadFrame
        val timeAhead = convertFramesNumberToDuration(framesAhead.coerceAtLeast(0), SAMPLE_RATE)
        stream.countInPositionAt(timeAhead)?.let { return it }
        val heard = stream.position - timeAhead
        if (heard >= iteration.start) return heard
        val iterationDuration = iteration.endExclusive - iteration.start
        val remainder = (heard - iteration.start).inWholeNanoseconds % iterationDuration.inWholeNanoseconds
        return iteration.endExclusive + remainder.nanoseconds
    }

    fun clickAtSwap(delayFrames: Int): SharedClick? {
        val sharedFrames = positionReadFrame - POSITION_TOLERANCE_FRAMES until sink.headFrame + delayFrames + IMMINENT_CLICK_FRAMES
        val frame =
            (clicks.map { it.first } + listOfNotNull(stream?.skippedClickFrame)).filter { it in sharedFrames }.minOrNull() ?: return null
        val framesAfterSwap = frame - positionReadFrame
        val tolerance = SAME_CLICK_TOLERANCE_FRAMES + framesAfterSwap / 4
        return SharedClick(frame, framesAfterSwap - tolerance..framesAfterSwap + tolerance)
    }

    fun silenceAfter(delayFrames: Int): Boolean {
        silenceFrame = sink.headFrame + delayFrames
        return delayFrames > 0
    }

    fun letClickFinish(delayFrames: Int, isContinued: Boolean, sharedClick: SharedClick?): Boolean {
        val swapFrame = maxOf(sink.headFrame + delayFrames, if (isContinued) positionReadFrame else 0)
        val frame = maxOf(swapFrame, sharedClick?.let { it.frame + 1 } ?: 0)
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
            reportProgress(iteration.start + convertFramesNumberToDuration(-framesLeft, SAMPLE_RATE))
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

    class SharedClick(val frame: Int, val expectedStart: IntRange)

    private companion object {
        const val SAMPLE_RATE = AudioSwitcher.SAMPLE_RATE
        const val TAG = "AudioOutput"
        const val CLICK_START_TOLERANCE_FRAMES = SAMPLE_RATE / 500
        const val IMMINENT_CLICK_FRAMES = SAMPLE_RATE / 20
        const val POSITION_TOLERANCE_FRAMES = SAMPLE_RATE / 500
        const val SAME_CLICK_TOLERANCE_FRAMES = SAMPLE_RATE / 100
        const val NEXT_CLICK_MARGIN_FRAMES = SAMPLE_RATE / 20
        val MIN_CHECK_INTERVAL = 10.milliseconds
    }
}
