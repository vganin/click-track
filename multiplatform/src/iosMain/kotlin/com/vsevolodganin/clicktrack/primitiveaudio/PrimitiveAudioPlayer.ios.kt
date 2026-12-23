package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.player.AudioSession
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import com.vsevolodganin.clicktrack.utils.time.rem
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioEngineConfigurationChangeNotification
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeCompletionDataPlayedBack
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionMediaServicesWereResetNotification
import platform.AVFAudio.IOBufferDuration
import platform.Foundation.NSNotificationCenter
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
@Inject
@SingleIn(PlayerServiceScope::class)
actual class PrimitiveAudioPlayer(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
    private val sharedAudioSession: AudioSession,
    private val logger: Logger,
) {

    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    private val audioSession = AVAudioSession.sharedInstance()

    private val audioFormat = AVAudioFormat(
        standardFormatWithSampleRate = SAMPLE_RATE.toDouble(),
        channels = 1u,
    )

    private val restarts = Channel<Unit>(Channel.CONFLATED)

    @Volatile
    private var areMediaServicesReset = false

    init {
        observe(AVAudioEngineConfigurationChangeNotification) { restarts.trySend(Unit) }
        observe(AVAudioSessionMediaServicesWereResetNotification) {
            areMediaServicesReset = true
            restarts.trySend(Unit)
        }
    }

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        try {
            restarts.tryReceive()
            playThroughRestarts(startingAt, singleIterationDuration, playerEvents, restarts, TimeSource.Monotonic) { position, events ->
                playOnNewEngine(position, singleIterationDuration, events, reportProgress, soundSourceProvider)
            }
        } finally {
            sharedAudioSession.deactivate(AudioSession.User.PLAYER)
        }
    }

    private suspend fun playOnNewEngine(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val startingAtInIteration = startingAt % singleIterationDuration
        val iterationSplitter = IterationSplitter(
            iterationFrames = convertDurationToFramesNumber(singleIterationDuration),
            startingAtFrame = convertDurationToFramesNumber(startingAtInIteration),
        )
        val samplesChunks = primitiveAudioMonoRenderer.renderToMonoSamples(playerEvents, soundSourceProvider)
            .chunked(BUFFER_LENGTH_IN_FRAMES, List<Float>::toFloatArray)
            .iterator()

        if (!samplesChunks.hasNext()) return

        areMediaServicesReset = false
        sharedAudioSession.activate(AudioSession.User.PLAYER)

        val audioEngine = AVAudioEngine()
        val audioPlayerNode = AVAudioPlayerNode()

        try {
            audioEngine.attachNode(audioPlayerNode)
            audioEngine.connect(audioPlayerNode, audioEngine.mainMixerNode, audioFormat)
            if (!audioEngine.startWithRetries()) {
                sharedAudioSession.reportPlaybackFailure()
                awaitCancellation()
            }
            audioPlayerNode.play()

            reportProgress(startingAtInIteration)

            coroutineScope {
                val iterationEnds = Channel<Unit>(Channel.UNLIMITED)
                val iterationEndsJob = launch {
                    for (iterationEnd in iterationEnds) {
                        reportProgress(Duration.ZERO)
                    }
                }
                val freeChunkSlots = Semaphore(MAX_QUEUED_CHUNKS)

                for (samplesChunk in samplesChunks) {
                    freeChunkSlots.acquire()

                    val parts = iterationSplitter.split(samplesChunk)
                    parts.forEachIndexed { index, part ->
                        audioPlayerNode.scheduleBuffer(
                            part.samples.toAVAudioPCMBuffer(),
                            completionHandler = {
                                if (part.endsIteration) {
                                    iterationEnds.trySend(Unit)
                                }
                                if (index == parts.lastIndex) {
                                    freeChunkSlots.release()
                                }
                            },
                        )
                    }
                }

                iterationEndsJob.cancel()
                audioPlayerNode.awaitScheduledBuffersPlayed()
            }
        } finally {
            if (!areMediaServicesReset) {
                audioPlayerNode.stop()
                audioEngine.stop()
            }
        }
    }

    private suspend fun AVAudioPlayerNode.awaitScheduledBuffersPlayed() {
        val played = CompletableDeferred<Unit>()
        scheduleBuffer(
            FloatArray(1).toAVAudioPCMBuffer(),
            completionCallbackType = AVAudioPlayerNodeCompletionDataPlayedBack,
            completionHandler = { played.complete(Unit) },
        )
        played.await()
    }

    private suspend fun AVAudioEngine.startWithRetries(): Boolean {
        repeat(ENGINE_START_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(ENGINE_START_RETRY_DELAY)
            if (startAndReturnError(null)) return true
        }
        logger.logError(TAG, "Failed to start the audio engine")
        return false
    }

    private fun observe(notificationName: String?, onReceive: () -> Unit) {
        NSNotificationCenter.defaultCenter.addObserverForName(notificationName, `object` = null, queue = null) { onReceive() }
    }

    actual fun prepare(soundSourceProvider: SoundSourceProvider) = Unit

    actual fun playingPosition(): Duration? = null

    actual fun stop() = Unit

    actual fun getLatencyMs(): Int {
        // TODO: This is too much oversimplified estimation, find a better solution
        val ioBufferDuration = audioSession.IOBufferDuration()
        val latencyMs = (ioBufferDuration * 1000.0).toInt() - BUFFER_LENGTH_IN_SECONDS * 1000
        return latencyMs.coerceAtLeast(0)
    }

    private fun FloatArray.toAVAudioPCMBuffer(): AVAudioPCMBuffer {
        val buffer = AVAudioPCMBuffer(
            pCMFormat = audioFormat,
            frameCapacity = size.toUInt(),
        ).apply {
            frameLength = size.toUInt()
        }

        if (isNotEmpty()) {
            val channelPtr = buffer.floatChannelData!![0]!!.reinterpret<ByteVar>()
            usePinned { pinned ->
                memcpy(channelPtr, pinned.addressOf(0), (size * Float.SIZE_BYTES).toULong())
            }
        }

        return buffer
    }

    private fun convertDurationToFramesNumber(duration: Duration): Int {
        return convertDurationToFramesNumber(duration, SAMPLE_RATE)
    }

    private companion object {
        const val TAG = "PrimitiveAudioPlayer"
        const val SAMPLE_RATE = 44100
        const val ENGINE_START_ATTEMPTS = 3
        val ENGINE_START_RETRY_DELAY = 300.milliseconds
        const val BUFFER_LENGTH_IN_SECONDS = 2
        const val BUFFER_LENGTH_IN_FRAMES = SAMPLE_RATE * BUFFER_LENGTH_IN_SECONDS
        const val MAX_QUEUED_CHUNKS = 2
    }
}
