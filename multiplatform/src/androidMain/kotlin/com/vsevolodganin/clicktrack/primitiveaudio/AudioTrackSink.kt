package com.vsevolodganin.clicktrack.primitiveaudio

import android.media.AudioTrack
import android.os.Build

internal class AudioTrackSink(val audioTrack: AudioTrack) : AudioSink {
    override val blockFrames = BLOCK_FRAMES
    override val firstFillFrames = if (supportsStartThreshold) FIRST_FILL_FRAMES else null
    override val headFrame: Int get() = audioTrack.playbackHeadPosition
    override val outputLatencyFrames = 0
    override val swapDelayFrames = 0

    init {
        lowerStartThreshold()
    }

    override fun write(samples: FloatArray): Int = audioTrack.write(samples, 0, samples.size, AudioTrack.WRITE_NON_BLOCKING)

    override fun play(delayFrames: Int) = audioTrack.play()

    override fun stop() {
        audioTrack.pause()
        audioTrack.flush()
        lowerStartThreshold()
    }

    private fun lowerStartThreshold() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audioTrack.setStartThresholdInFrames(BLOCK_FRAMES)
        }
    }

    private companion object {
        const val BLOCK_FRAMES = AudioSwitcher.SAMPLE_RATE / 100
        const val FIRST_FILL_FRAMES = BLOCK_FRAMES * 10
        val supportsStartThreshold = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }
}
