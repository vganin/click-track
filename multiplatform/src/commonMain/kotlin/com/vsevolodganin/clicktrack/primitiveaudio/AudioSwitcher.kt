package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

internal class AudioSwitcher(
    sinks: List<Lazy<AudioSink>>,
    private val renderer: PrimitiveAudioMonoRenderer,
    logger: Logger,
) {
    private val outputs = sinks.map { sink -> lazy { AudioOutput(sink.value, logger) } }
    private var current: AudioOutput? = null
    private var ringing: AudioOutput? = null

    fun prepare(soundSourceProvider: SoundSourceProvider) {
        ClickSoundType.entries.forEach { type -> soundSourceProvider.provide(type)?.let(renderer::monoSamples) }
    }

    suspend fun play(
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
            renderer = renderer,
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

    fun playingPosition(): Duration? = current?.position()

    fun stop() {
        current?.stop()
        current = null
        ringing?.stop()
        ringing = null
    }

    companion object {
        const val SAMPLE_RATE = 44100
        const val SINK_COUNT = 3
        private const val SAME_CLICK_TOLERANCE_FRAMES = SAMPLE_RATE / 100
        private val REFILL_INTERVAL = 500.milliseconds
    }
}
