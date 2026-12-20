package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioProvider
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveFloatAudioData
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.math.abs
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@SingleIn(ApplicationScope::class)
@Inject
class SoundWaveforms(
    private val primitiveAudioProvider: PrimitiveAudioProvider,
) {
    private val cache = mutableMapOf<String, List<Float>>()
    private val mutex = Mutex()

    suspend fun get(uri: String): List<Float> {
        mutex.withLock { cache[uri] }?.let { return it }
        val peaks = withContext(Dispatchers.Default) {
            runCatching { primitiveAudioProvider.get(ClickSoundSource(uri)) }
                .getOrNull()
                ?.let { waveformPeaks(it) }
                .orEmpty()
        }
        mutex.withLock { cache[uri] = peaks }
        return peaks
    }
}

const val WAVEFORM_BAR_COUNT = 40
private const val SILENCE_THRESHOLD = 0.01f
private const val MIN_AUDIBLE_FRAMES = 64

fun waveformPeaks(audio: PrimitiveFloatAudioData, barCount: Int = WAVEFORM_BAR_COUNT): List<Float> {
    val channelCount = audio.channelCount.coerceAtLeast(1)
    val frameCount = audio.samples.size / channelCount
    if (frameCount == 0) return emptyList()

    val mono = FloatArray(frameCount) { frame ->
        var peak = 0f
        for (channel in 0 until channelCount) {
            peak = max(peak, abs(audio.samples[frame * channelCount + channel]))
        }
        peak
    }

    val lastAudible = mono.indexOfLast { it > SILENCE_THRESHOLD }
    val audibleFrames = max(lastAudible + 1, MIN_AUDIBLE_FRAMES).coerceAtMost(frameCount)

    return List(barCount) { bar ->
        val from = bar * audibleFrames / barCount
        val to = max(from + 1, (bar + 1) * audibleFrames / barCount).coerceAtMost(audibleFrames)
        var peak = 0f
        for (index in from until to) {
            peak = max(peak, mono[index])
        }
        peak.coerceIn(0f, 1f)
    }
}
