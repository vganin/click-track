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
import kotlin.time.Duration.Companion.seconds

@Inject
@SingleIn(PlayerServiceScope::class)
actual class PrimitiveAudioPlayer(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
    audioManager: AudioManager,
    private val logger: Logger,
) {
    private val audioSessionId: Int = audioManager.generateAudioSessionId()

    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    private val sinks = List(TRACK_COUNT) { lazy { AudioTrackSink(createAudioTrack()) } }
    private val switcher = AudioSwitcher(sinks, primitiveAudioMonoRenderer, logger)

    actual fun prepare(soundSourceProvider: SoundSourceProvider) = primitiveAudioMonoRenderer.prepare(soundSourceProvider)

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) = switcher.play(startingAt, singleIterationDuration, playerEvents, reportProgress, soundSourceProvider)

    actual fun playingPosition(): Duration? = switcher.playingPosition()

    actual fun stop() = switcher.stop()

    private fun createAudioTrack() = AudioTrack(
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

    actual fun getLatencyMs(): Int {
        try {
            val getLatencyMethod = AudioTrack::class.java.getMethod("getLatency")
            return getLatencyMethod.invoke(sinks.first().value.audioTrack) as Int -
                BUFFER_LENGTH_IN_SECONDS.seconds.inWholeMilliseconds.toInt()
        } catch (throwable: Throwable) {
            logger.logError(TAG, "Failed to get latency using getLatency method", throwable)
        }
        return 0
    }

    private companion object {
        const val TAG = "PrimitiveAudioPlayer"

        const val SAMPLE_RATE = AudioSwitcher.SAMPLE_RATE
        const val TRACK_COUNT = 3
        const val BUFFER_LENGTH_IN_SECONDS = 4
        const val BUFFER_LENGTH_IN_FRAMES = SAMPLE_RATE * BUFFER_LENGTH_IN_SECONDS
    }
}
