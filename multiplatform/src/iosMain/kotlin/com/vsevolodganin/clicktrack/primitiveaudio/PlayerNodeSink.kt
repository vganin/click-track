package com.vsevolodganin.clicktrack.primitiveaudio

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioTime
import platform.AVFAudio.IOBufferDuration
import platform.AVFAudio.outputLatency
import platform.QuartzCore.CACurrentMediaTime
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal class PlayerNodeSink(private val node: AVAudioPlayerNode, private val format: AVAudioFormat) : AudioSink {
    override val blockFrames = AudioSwitcher.SAMPLE_RATE / 20
    override val firstFillFrames = blockFrames * 2

    override val headFrame: Int
        get() {
            lastHeadFrame = maxOf(lastHeadFrame, currentHeadFrame() ?: -swapDelayFrames)
            return lastHeadFrame
        }

    override val outputLatencyFrames: Int
        get() = (AVAudioSession.sharedInstance().outputLatency * AudioSwitcher.SAMPLE_RATE).toInt()

    override val swapDelayFrames: Int
        get() = ((AVAudioSession.sharedInstance().IOBufferDuration * 2 + START_TIME) * AudioSwitcher.SAMPLE_RATE).toInt()

    private var framesScheduled = 0
    private var lastHeadFrame = Int.MIN_VALUE
    private var startHostTime: Double? = null

    override fun write(samples: FloatArray): Int {
        if (framesScheduled + samples.size - headFrame.coerceAtLeast(0) > CAPACITY_FRAMES) return 0
        node.scheduleBuffer(samples.toPcmBuffer(), completionHandler = null)
        framesScheduled += samples.size
        return samples.size
    }

    override fun play(delayFrames: Int) {
        if (delayFrames == 0) {
            node.play()
            return
        }
        val hostTime = CACurrentMediaTime() + delayFrames.toDouble() / AudioSwitcher.SAMPLE_RATE
        startHostTime = hostTime
        node.playAtTime(AVAudioTime(hostTime = AVAudioTime.hostTimeForSeconds(hostTime)))
    }

    override fun stop() {
        node.stop()
        framesScheduled = 0
        lastHeadFrame = Int.MIN_VALUE
        startHostTime = null
    }

    private fun currentHeadFrame(): Int? =
        renderedHeadFrame() ?: startHostTime?.let { ((CACurrentMediaTime() - it) * AudioSwitcher.SAMPLE_RATE).toInt() }

    private fun renderedHeadFrame(): Int? {
        val renderTime = node.lastRenderTime?.takeIf(AVAudioTime::isHostTimeValid) ?: return null
        val playerTime = node.playerTimeForNodeTime(renderTime) ?: return null
        val secondsSinceRender = CACurrentMediaTime() - AVAudioTime.secondsForHostTime(renderTime.hostTime)
        val seconds = playerTime.sampleTime / playerTime.sampleRate + secondsSinceRender.coerceIn(-MAX_RENDER_AGE, MAX_RENDER_AGE)
        return (seconds * AudioSwitcher.SAMPLE_RATE).toInt()
    }

    private fun FloatArray.toPcmBuffer(): AVAudioPCMBuffer {
        val buffer = AVAudioPCMBuffer(pCMFormat = format, frameCapacity = size.toUInt())
        buffer.frameLength = size.toUInt()
        usePinned { pinned ->
            memcpy(buffer.floatChannelData!![0]!!.reinterpret<ByteVar>(), pinned.addressOf(0), (size * Float.SIZE_BYTES).toULong())
        }
        return buffer
    }

    private companion object {
        const val CAPACITY_FRAMES = AudioSwitcher.SAMPLE_RATE * 4
        const val MAX_RENDER_AGE = 0.2
        const val START_TIME = 0.04
    }
}
