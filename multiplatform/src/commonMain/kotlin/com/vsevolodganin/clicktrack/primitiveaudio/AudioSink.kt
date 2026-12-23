package com.vsevolodganin.clicktrack.primitiveaudio

internal interface AudioSink {
    val blockFrames: Int
    val firstFillFrames: Int?
    val headFrame: Int
    val outputLatencyFrames: Int
    val swapDelayFrames: Int

    fun write(samples: FloatArray): Int

    fun play(delayFrames: Int)

    fun stop()
}
