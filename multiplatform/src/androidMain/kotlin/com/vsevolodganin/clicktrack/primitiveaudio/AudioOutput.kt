package com.vsevolodganin.clicktrack.primitiveaudio

import android.media.AudioTrack
import android.os.Build
import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds

internal class AudioOutput(val audioTrack: AudioTrack, private val logger: Logger) {
    private var stream: PlaybackStream? = null
    private var iterationDuration = Duration.ZERO
    private var unwrittenSamples = FloatArray(0)
    private var framesWritten = 0
    private var endFrame: Int? = null
    private var silenceFrame = 0
    private val clicks = ArrayDeque<IntRange>()
    private val iterationStarts = ArrayDeque<Int>()

    val startsWithClick: Boolean get() = clicks.firstOrNull()?.let { it.first < CLICK_START_TOLERANCE_FRAMES } == true

    val isEnded: Boolean get() = endFrame?.let { framesUntil(it) <= 0 } == true

    fun load(stream: PlaybackStream, iterationDuration: Duration) {
        this.stream = stream
        this.iterationDuration = iterationDuration
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioTrack.setStartThresholdInFrames(BLOCK_FRAMES)
            fill(maxFrames = FIRST_FILL_FRAMES)
        } else {
            fill()
        }
    }

    fun start() = audioTrack.play()

    fun stop() {
        audioTrack.pause()
        audioTrack.flush()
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
            val result = audioTrack.write(unwrittenSamples, 0, unwrittenSamples.size, AudioTrack.WRITE_NON_BLOCKING)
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

    fun position(): Duration? {
        val position = stream?.position ?: return null
        val framesAhead = framesUntil(endFrame ?: (framesWritten + unwrittenSamples.size))
        val heard = position - convertFramesNumberToDuration(framesAhead.coerceAtLeast(0), SAMPLE_RATE)
        val remainder = (heard.inWholeNanoseconds % iterationDuration.inWholeNanoseconds)
        return if (heard.isNegative()) iterationDuration + remainder.nanoseconds else heard
    }

    fun framesUntilImminentClick(): Int? = clicks
        .firstOrNull { framesUntil(it.first) >= 0 }
        ?.let { framesUntil(it.first) }
        ?.takeIf { it < IMMINENT_CLICK_FRAMES }

    fun framesUntilKeptClick(): Int? = framesUntilImminentClick()?.takeIf { it < framesUntil(silenceFrame) }

    fun letClickFinish(includeImminent: Boolean): Boolean {
        val frame = audioTrack.playbackHeadPosition + if (includeImminent) IMMINENT_CLICK_FRAMES else 0
        while (clicks.isNotEmpty() && framesUntil(clicks.first().last) < 0) clicks.removeFirst()
        val click = clicks.firstOrNull()?.takeIf { it.first - frame < 0 } ?: return false
        val nextClickStart = clicks.getOrNull(1)?.first
        silenceFrame = if (nextClickStart == null) click.last else minOf(click.last, nextClickStart - NEXT_CLICK_MARGIN_FRAMES)
        return framesUntil(silenceFrame) > 0
    }

    fun timeUntilSilenced(): Duration = timeUntil(silenceFrame)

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
        val block = stream?.takeIf { endFrame == null }?.render(BLOCK_FRAMES)
        if (block == null) {
            if (endFrame == null) endFrame = framesWritten
            return FloatArray(BLOCK_FRAMES)
        }
        while (clicks.isNotEmpty() && framesUntil(clicks.first().last) < 0) clicks.removeFirst()
        block.clicks.forEach { clicks += framesWritten + it.first..framesWritten + it.last }
        block.iterationStarts.forEach { iterationStarts += framesWritten + it }
        return block.samples
    }

    private fun framesUntil(frame: Int): Int = frame - audioTrack.playbackHeadPosition

    private fun timeUntil(frame: Int): Duration =
        convertFramesNumberToDuration(framesUntil(frame).coerceAtLeast(0), SAMPLE_RATE)

    companion object {
        const val SAMPLE_RATE = 44100
        private const val TAG = "AudioOutput"
        private const val BLOCK_FRAMES = SAMPLE_RATE / 100
        private const val FIRST_FILL_FRAMES = BLOCK_FRAMES * 10
        private const val CLICK_START_TOLERANCE_FRAMES = SAMPLE_RATE / 500
        private const val IMMINENT_CLICK_FRAMES = SAMPLE_RATE / 20
        private const val NEXT_CLICK_MARGIN_FRAMES = SAMPLE_RATE * 3 / 100
        private val MIN_CHECK_INTERVAL = 10.milliseconds
    }
}
