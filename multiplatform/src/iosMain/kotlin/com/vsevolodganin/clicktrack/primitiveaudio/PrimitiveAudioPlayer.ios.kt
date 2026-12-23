package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.time.rem
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.get
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeCompletionDataPlayedBack
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.IOBufferDuration
import platform.AVFAudio.setActive
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
@Inject
@SingleIn(PlayerServiceScope::class)
actual class PrimitiveAudioPlayer(
    primitiveAudioMonoRendererFactory: PrimitiveAudioMonoRenderer.Factory,
) {

    private val primitiveAudioMonoRenderer = primitiveAudioMonoRendererFactory.create(SAMPLE_RATE)

    private val audioSession = AVAudioSession.sharedInstance()

    private val audioEngine = AVAudioEngine()

    private val audioPlayerNode = AVAudioPlayerNode()

    private val audioFormat = AVAudioFormat(
        standardFormatWithSampleRate = SAMPLE_RATE.toDouble(),
        channels = 1u,
    )

    init {
        with(audioEngine) {
            attachNode(audioPlayerNode)
            connect(audioPlayerNode, mainMixerNode, audioFormat)
            prepare()
        }
    }

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val singleIterationInFrames = convertDurationToFramesNumber(singleIterationDuration)
        val startingAtInIteration = startingAt % singleIterationDuration
        val iterationSplitter = IterationSplitter(
            iterationFrames = singleIterationInFrames,
            startingAtFrame = convertDurationToFramesNumber(startingAtInIteration),
        )
        val samplesChunks = primitiveAudioMonoRenderer.renderToMonoSamples(playerEvents, soundSourceProvider)
            .chunked(BUFFER_LENGTH_IN_FRAMES, List<Float>::toFloatArray)
            .iterator()

        if (!samplesChunks.hasNext()) return

        try {
            audioSession.setActive(true, error = null)
            audioEngine.startAndReturnError(null)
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
                awaitScheduledBuffersPlayed()
            }
        } finally {
            audioPlayerNode.stop()
            audioEngine.stop()
            audioSession.setActive(false, error = null)
        }
    }

    private suspend fun awaitScheduledBuffersPlayed() {
        val played = CompletableDeferred<Unit>()
        audioPlayerNode.scheduleBuffer(
            FloatArray(1).toAVAudioPCMBuffer(),
            completionCallbackType = AVAudioPlayerNodeCompletionDataPlayedBack,
            completionHandler = { played.complete(Unit) },
        )
        played.await()
    }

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
        const val SAMPLE_RATE = 44100
        const val BUFFER_LENGTH_IN_SECONDS = 2
        const val BUFFER_LENGTH_IN_FRAMES = SAMPLE_RATE * BUFFER_LENGTH_IN_SECONDS
        const val MAX_QUEUED_CHUNKS = 2
    }
}
