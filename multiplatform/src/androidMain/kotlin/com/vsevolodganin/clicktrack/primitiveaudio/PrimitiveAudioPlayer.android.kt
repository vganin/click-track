package com.vsevolodganin.clicktrack.primitiveaudio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

@Inject
@SingleIn(PlayerServiceScope::class)
actual class PrimitiveAudioPlayer(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
    audioManager: AudioManager,
    private val logger: Logger,
) {
    private val audioSessionId: Int = audioManager.generateAudioSessionId()

    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    private val outputs = List(OUTPUT_COUNT) { lazy { AudioOutput(createAudioTrack(), logger) } }
    private var current: AudioOutput? = null
    private var ringing: AudioOutput? = null

    actual fun prepare(soundSourceProvider: SoundSourceProvider) {
        ClickSoundType.entries.forEach { type -> soundSourceProvider.provide(type)?.let(primitiveAudioMonoRenderer::monoSamples) }
    }

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val output = outputs.first { it.value !== current && it.value !== ringing }.value
        val sharedClickStart = (ringing?.framesUntilKeptClick() ?: current?.framesUntilImminentClick())
            ?.let { it - SAME_CLICK_TOLERANCE_FRAMES..it + SAME_CLICK_TOLERANCE_FRAMES }
            ?: IntRange.EMPTY
        val stream = PlaybackStream(
            playerEvents = playerEvents,
            soundSourceProvider = soundSourceProvider,
            renderer = primitiveAudioMonoRenderer,
            sampleRate = SAMPLE_RATE,
            startingAt = startingAt,
            iterationDuration = singleIterationDuration,
            skippedClickStart = sharedClickStart,
        )
        output.load(stream, singleIterationDuration)
        replaceCurrentWith(output, isClickShared = stream.hasSkippedClick)
        reportProgress(startingAt)
        if (!output.fill()) return

        while (!output.isEnded) {
            delay(minOf(REFILL_INTERVAL, output.timeUntilNextIteration(), ringing?.timeUntilSilenced() ?: REFILL_INTERVAL))
            silenceFinishedClick()
            output.reportIterations(reportProgress)
            if (!output.fill()) return
        }
    }

    private fun replaceCurrentWith(next: AudioOutput, isClickShared: Boolean) {
        val previous = current
        if (previous != null && !next.startsWithClick && previous.letClickFinish(includeImminent = isClickShared)) {
            ringing?.stop()
            ringing = previous
        } else {
            previous?.stop()
        }
        next.start()
        current = next
    }

    private fun silenceFinishedClick() {
        val output = ringing ?: return
        if (output.timeUntilSilenced() == Duration.ZERO) {
            output.stop()
            ringing = null
        }
    }

    actual fun playingPosition(): Duration? = current?.position()

    actual fun stop() {
        current?.stop()
        current = null
        ringing?.stop()
        ringing = null
    }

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
            return getLatencyMethod.invoke(outputs.first().value.audioTrack) as Int -
                BUFFER_LENGTH_IN_SECONDS.seconds.inWholeMilliseconds.toInt()
        } catch (throwable: Throwable) {
            logger.logError(TAG, "Failed to get latency using getLatency method", throwable)
        }
        return 0
    }

    private companion object {
        const val TAG = "PrimitiveAudioPlayer"

        const val SAMPLE_RATE = AudioOutput.SAMPLE_RATE
        const val BUFFER_LENGTH_IN_SECONDS = 4
        const val BUFFER_LENGTH_IN_FRAMES = SAMPLE_RATE * BUFFER_LENGTH_IN_SECONDS
        const val OUTPUT_COUNT = 3
        const val SAME_CLICK_TOLERANCE_FRAMES = SAMPLE_RATE / 100

        val REFILL_INTERVAL = 500.milliseconds
    }
}
