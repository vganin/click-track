package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.resampler.MultiChannelResampler
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject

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
    private val preparedMonoSamples = mutableMapOf<ClickSoundSource, FloatArray?>()

    fun prepare(soundSourceProvider: SoundSourceProvider) {
        ClickSoundType.entries.forEach { type -> soundSourceProvider.provide(type)?.let(::monoSamples) }
    }

    fun monoSamples(soundSource: ClickSoundSource): FloatArray? = preparedMonoSamples.getOrPut(soundSource) {
        getAudioData(soundSource)?.let { audioData ->
            FloatArray(audioData.samples.size / audioData.channelCount) { frame ->
                var sum = 0f
                repeat(audioData.channelCount) { channel -> sum += audioData.samples[frame * audioData.channelCount + channel] }
                sum / audioData.channelCount
            }
        }
    }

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
            val audioData = primitiveAudioProvider.get(soundSource) ?: return@getOrPut null
            AudioData(
                samples = MultiChannelResampler(
                    channelCount = audioData.channelCount,
                    inputRate = audioData.sampleRate,
                    outputRate = targetSampleRate,
                    quality = MultiChannelResampler.Quality.Medium,
                ).resample(audioData.samples),
                channelCount = audioData.channelCount,
            )
        }
    }

    private class AudioData(
        val samples: FloatArray,
        val channelCount: Int,
    )
}
