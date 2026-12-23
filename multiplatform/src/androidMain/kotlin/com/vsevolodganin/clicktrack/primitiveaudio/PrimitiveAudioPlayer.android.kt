package com.vsevolodganin.clicktrack.primitiveaudio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.yield

@Inject
@SingleIn(PlayerServiceScope::class)
actual class PrimitiveAudioPlayer(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
    audioManager: AudioManager,
    private val logger: Logger,
) {
    private val audioSessionId: Int = audioManager.generateAudioSessionId()

    private val audioTrack: AudioTrack = AudioTrack(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build(),
        BUFFER_LENGTH_IN_FRAMES * Float.SIZE_BYTES,
        AudioTrack.MODE_STREAM,
        audioSessionId,
    )

    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        try {
            val samplesNumber = convertDurationToFramesNumber(singleIterationDuration)
            val samplesChunks = primitiveAudioMonoRenderer.renderToMonoSamples(playerEvents, soundSourceProvider)
                .chunked(BUFFER_LENGTH_IN_FRAMES, List<Float>::toFloatArray)
                .iterator()

            if (!samplesChunks.hasNext()) return

            audioTrack.play()

            reportProgress(startingAt)

            audioTrack.notificationMarkerPosition = samplesNumber - convertDurationToFramesNumber(startingAt)
            audioTrack.setPlaybackPositionUpdateListener(
                object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(track: AudioTrack) {
                        reportProgress(Duration.ZERO)
                        audioTrack.notificationMarkerPosition += samplesNumber
                    }

                    override fun onPeriodicNotification(track: AudioTrack) = Unit
                },
            )

            var framesWritten = 0
            for (samplesChunk in samplesChunks) {
                var samplesWritten = 0
                while (samplesWritten < samplesChunk.size) {
                    yield()

                    val result = audioTrack.write(
                        samplesChunk,
                        samplesWritten,
                        samplesChunk.size - samplesWritten,
                        AudioTrack.WRITE_NON_BLOCKING,
                    )

                    if (result == 0) {
                        delay(BUFFER_LENGTH_IN_SECONDS.seconds / 2)
                    } else if (result > 0) {
                        yield()
                        samplesWritten += result
                        framesWritten += result
                    } else {
                        logger.logError(TAG, "Got unexpected result: $result")
                        return
                    }
                }
            }

            audioTrack.setPlaybackPositionUpdateListener(null)
            fillBufferWithSilence()
            while (audioTrack.playbackHeadPosition < framesWritten) {
                val remainingFrames = framesWritten - audioTrack.playbackHeadPosition
                delay(convertFramesNumberToDuration(remainingFrames, SAMPLE_RATE).coerceAtLeast(MIN_END_CHECK_INTERVAL))
            }
        } finally {
            audioTrack.setPlaybackPositionUpdateListener(null)
            audioTrack.pause()
            audioTrack.flush()
        }
    }

    private fun fillBufferWithSilence() {
        val silence = FloatArray(audioTrack.bufferCapacityInFrames)
        val result = audioTrack.write(silence, 0, silence.size, AudioTrack.WRITE_NON_BLOCKING)
        if (result < 0) {
            logger.logError(TAG, "Failed to write trailing silence: $result")
        }
    }

    actual fun getLatencyMs(): Int {
        try {
            val getLatencyMethod = AudioTrack::class.java.getMethod("getLatency")
            return getLatencyMethod.invoke(audioTrack) as Int - BUFFER_LENGTH_IN_SECONDS.seconds.inWholeMilliseconds.toInt()
        } catch (throwable: Throwable) {
            logger.logError(TAG, "Failed to get latency using getLatency method", throwable)
        }
        return 0
    }

    private fun convertDurationToFramesNumber(duration: Duration): Int {
        return convertDurationToFramesNumber(duration, SAMPLE_RATE)
    }

    private companion object {
        const val TAG = "PrimitiveAudioPlayer"

        const val SAMPLE_RATE = 44100
        const val BUFFER_LENGTH_IN_SECONDS = 2
        const val BUFFER_LENGTH_IN_FRAMES = SAMPLE_RATE * BUFFER_LENGTH_IN_SECONDS

        val MIN_END_CHECK_INTERVAL = 10.milliseconds
    }
}
