package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal class AudioOutput(private val sink: AudioSink, private val logger: Logger) {
    private var stream: PlaybackStream? = null
    private var unwrittenSamples = FloatArray(0)
    private var framesWritten = 0
    private var endFrame: Int? = null
    private var silenceFrame = 0
    private var positionReadFrame = 0
    private val clicks = ArrayDeque<IntRange>()
    private val jumps = ArrayDeque<PlaybackStream.Jump>()

    val startsWithClick: Boolean get() = clicks.firstOrNull()?.let { it.first < CLICK_START_TOLERANCE_FRAMES } == true

    val isStarted: Boolean get() = sink.headFrame >= 0

    val swapDelayFrames: Int get() = sink.swapDelayFrames

    val isEnded: Boolean get() = endFrame?.let { framesUntil(it) <= -sink.outputLatencyFrames } == true

    fun load(stream: PlaybackStream) {
        this.stream = stream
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
        jumps.clear()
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
        val jump = jumps.firstOrNull { it.frame > positionReadFrame }
        if (jump != null) {
            return jump.from.range.endExclusive - convertFramesNumberToDuration(jump.frame - positionReadFrame, SAMPLE_RATE)
        }
        val framesAhead = (endFrame ?: (framesWritten + unwrittenSamples.size)) - positionReadFrame
        return stream.position - convertFramesNumberToDuration(framesAhead.coerceAtLeast(0), SAMPLE_RATE)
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

    fun timeUntilNextJump(): Duration =
        jumps.firstOrNull()?.let { timeUntil(it.frame).coerceAtLeast(MIN_CHECK_INTERVAL) } ?: Duration.INFINITE

    fun reportJumps(reportProgress: (PlayedPosition) -> Unit) {
        while (true) {
            val jump = jumps.firstOrNull() ?: return
            val framesLeft = framesUntil(jump.frame)
            if (framesLeft > 0) return
            jumps.removeFirst()
            reportProgress(
                PlayedPosition(
                    position = jump.to.range.start + convertFramesNumberToDuration(-framesLeft, SAMPLE_RATE),
                    segment = jump.to,
                ),
            )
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
        block.jumps.forEach { jumps += PlaybackStream.Jump(framesWritten + it.frame, it.from, it.to) }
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
