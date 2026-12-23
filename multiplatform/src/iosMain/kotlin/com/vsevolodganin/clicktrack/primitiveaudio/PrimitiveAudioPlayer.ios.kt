package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.player.AudioSession
import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioEngineConfigurationChangeNotification
import platform.AVFAudio.AVAudioFormat
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionMediaServicesWereResetNotification
import platform.AVFAudio.IOBufferDuration
import platform.AVFAudio.outputLatency
import platform.Foundation.NSNotificationCenter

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

    private var engine: Engine? = null

    actual suspend fun play(
        startingAt: Duration,
        singleIterationDuration: Duration,
        playerEvents: Sequence<PlayerEvent>,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        var isEngineStopped = restarts.tryReceive().isSuccess
        playThroughRestarts(startingAt, singleIterationDuration, playerEvents, restarts, TimeSource.Monotonic) { position, events ->
            if (isEngineStopped) releaseEngine()
            isEngineStopped = true
            val switcher = (engine ?: startEngine()).switcher
            switcher.play(position, singleIterationDuration, events, reportProgress, soundSourceProvider)
        }
    }

    private suspend fun startEngine(): Engine {
        areMediaServicesReset = false
        sharedAudioSession.activate(AudioSession.User.PLAYER)

        val audioEngine = AVAudioEngine()
        val nodes = List(NODE_COUNT) { AVAudioPlayerNode() }
        nodes.forEach { node ->
            audioEngine.attachNode(node)
            audioEngine.connect(node, audioEngine.mainMixerNode, audioFormat)
        }
        if (!audioEngine.startWithRetries()) {
            sharedAudioSession.reportPlaybackFailure()
            awaitCancellation()
        }

        val sinks = nodes.map { node -> lazyOf(PlayerNodeSink(node, audioFormat)) }
        return Engine(audioEngine, AudioSwitcher(sinks, primitiveAudioMonoRenderer, logger)).also { engine = it }
    }

    private fun releaseEngine() {
        val released = engine ?: return
        engine = null
        if (!areMediaServicesReset) {
            released.switcher.stop()
            released.audioEngine.stop()
        }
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

    actual fun prepare(soundSourceProvider: SoundSourceProvider) = primitiveAudioMonoRenderer.prepare(soundSourceProvider)

    actual fun playingPosition(): Duration? = engine?.switcher?.playingPosition()

    actual fun stop() {
        releaseEngine()
        sharedAudioSession.deactivate(AudioSession.User.PLAYER)
    }

    actual fun getLatencyMs(): Int = (audioSession.outputLatency * 1000).toInt()

    private class Engine(val audioEngine: AVAudioEngine, val switcher: AudioSwitcher)

    private companion object {
        const val TAG = "PrimitiveAudioPlayer"
        const val SAMPLE_RATE = AudioSwitcher.SAMPLE_RATE
        const val NODE_COUNT = 6
        const val ENGINE_START_ATTEMPTS = 3
        val ENGINE_START_RETRY_DELAY = 300.milliseconds
    }
}
