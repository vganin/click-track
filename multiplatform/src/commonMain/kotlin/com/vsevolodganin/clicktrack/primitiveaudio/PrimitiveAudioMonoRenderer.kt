package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.resampler.MultiChannelResampler
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.math.pow
import kotlin.math.roundToInt

@AssistedInject
class PrimitiveAudioMonoRenderer(
    @Assisted private val targetSampleRate: Int,
    private val primitiveAudioProvider: PrimitiveAudioProvider,
) {
    @AssistedFactory
    fun interface Factory {
        fun create(targetSampleRate: Int): PrimitiveAudioMonoRenderer
    }

    private val preparedSamples = mutableMapOf<ClickSoundSource, AudioData?>()
    private val decodedFiles = mutableMapOf<String, PrimitiveFloatAudioData?>()

    fun renderToMonoSamples(events: Sequence<PlayerEvent>, soundSourceProvider: SoundSourceProvider): Sequence<Float> {
        return events
            .flatMap { playerEvent ->
                val audioData = playerEvent.soundType
                    ?.let(soundSourceProvider::provide)
                    ?.let(::getAudioData)
                    ?: AudioData(samples = FloatArray(0), channelCount = 1)

                val audioFrames = audioData.samples
                    .asSequence()
                    .chunked(audioData.channelCount)
                    .toList()

                val totalFramesNumber = convertDurationToSamplesNumber(
                    duration = playerEvent.duration,
                    sampleRate = targetSampleRate,
                )

                sequence {
                    audioFrames
                        .take(totalFramesNumber)
                        .forEach { frame ->
                            yield(frame.sumOf { sample -> sample.toDouble() / frame.size }.toFloat())
                        }

                    val restSilenceFramesNumber = maxOf(0, totalFramesNumber - audioFrames.size)
                    repeat(restSilenceFramesNumber) {
                        yield(0f)
                    }
                }
            }
    }

    private fun getAudioData(soundSource: ClickSoundSource): AudioData? {
        return preparedSamples.getOrPut(soundSource) {
            val audioData = decodedFiles.getOrPut(soundSource.uri) { primitiveAudioProvider.get(ClickSoundSource(soundSource.uri)) }
                ?: return@getOrPut null
            val resampled = MultiChannelResampler(
                channelCount = audioData.channelCount,
                inputRate = pitchedSampleRate(audioData.sampleRate, soundSource.pitch),
                outputRate = targetSampleRate,
                quality = MultiChannelResampler.Quality.Medium,
            ).resample(audioData.samples)
            val volume = soundSource.volume.coerceIn(ClickSoundSource.VOLUME_RANGE)
            AudioData(
                samples = if (volume == 1f) resampled else FloatArray(resampled.size) { resampled[it] * volume },
                channelCount = audioData.channelCount,
            )
        }
    }

    private fun pitchedSampleRate(sampleRate: Int, pitch: Int): Int {
        val semitones = pitch.coerceIn(ClickSoundSource.PITCH_RANGE)
        return (sampleRate * 2.0.pow(semitones / 12.0)).roundToInt()
    }

    private class AudioData(
        val samples: FloatArray,
        val channelCount: Int,
    )
}
