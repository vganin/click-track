package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeMark
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeSource
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioPlayer
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.withContext

@SingleIn(PlayerServiceScope::class)
@Inject
class Player(
    private val playerDispatcher: PlayerDispatcher,
    private val primitiveAudioPlayer: PrimitiveAudioPlayer,
    private val clickSoundsRepository: ClickSoundsRepository,
    private val playableContentProvider: PlayableContentProvider,
    private val userSelectedSounds: UserSelectedSounds,
    private val latencyTracker: LatencyTracker,
    private val logger: Logger,
) {
    data class Input(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val seekCount: Int = 0,
    )

    private val playbackState = MutableStateFlow<InternalPlaybackState?>(null)
    private val pausedState = MutableStateFlow(false)
    private var currentRun: Run? = null

    suspend fun play(input: Flow<Input>) {
        try {
            coroutineScope {
                input.collectLatest { input ->
                    playInput(input)
                }
            }
        } catch (_: CancellationException) {
            // Cancelling from inside means normal playback end, hence ignore
        } finally {
            primitiveAudioPlayer.stop()
            playbackState.value = null
        }
    }

    fun pause() {
        pausedState.value = true
    }

    fun resume() {
        pausedState.value = false
    }

    private suspend fun CoroutineScope.playInput(input: Input) {
        val id = input.id
        val soundsFlow = soundsFlow(input.soundsId).distinctUntilChanged()
        when (id) {
            is ClickTrackId -> {
                combine(playableContentProvider.clickTrackFlow(id), soundsFlow, ::Pair)
                    .withIndex()
                    .collectLatest inner@{ (index, content) ->
                        val (clickTrack, sounds) = content
                        clickTrack ?: return@inner
                        pausable(
                            id = id,
                            duration = clickTrack.durationInTime,
                            startAt = if (index == 0) input.startAtProgress else null,
                            seekCount = input.seekCount,
                        ) { progress, onHeard ->
                            play(id, clickTrack, progress, sounds, input.seekCount, onHeard)
                            cancel()
                        }
                    }
            }
            TwoLayerPolyrhythmId -> {
                combine(playableContentProvider.twoLayerPolyrhythmFlow(), soundsFlow, ::Pair)
                    .withIndex()
                    .collectLatest { (index, content) ->
                        val (polyrhythm, sounds) = content
                        pausable(
                            id = TwoLayerPolyrhythmId,
                            duration = polyrhythm.durationInTime,
                            startAt = if (index == 0) input.startAtProgress else null,
                            seekCount = input.seekCount,
                        ) { progress, onHeard ->
                            play(polyrhythm, progress, sounds, input.seekCount, onHeard)
                            cancel()
                        }
                    }
            }
        }
    }

    private suspend inline fun pausable(
        id: PlayableId,
        duration: Duration,
        startAt: Double?,
        seekCount: Int,
        crossinline play: suspend (startAt: Double?, onHeard: () -> Unit) -> Unit,
    ) {
        var savedProgress: Double? = startAt
        var isSeekPending = startAt != null
        pausedState.collectLatest { isPaused ->
            if (!isPaused) {
                play(savedProgress) { isSeekPending = false }
            } else {
                if (!isSeekPending) {
                    savedProgress = heardProgress(id)
                }
                primitiveAudioPlayer.stop()
                savedProgress?.let { showPausedAt(id, duration, it, seekCount) }
            }
        }
    }

    private fun continuedProgress(id: PlayableId): Double? {
        val run = currentRun?.takeIf { it.id == id }
        val playingPosition = primitiveAudioPlayer.playingPosition()
        if (run != null && playingPosition != null) return playingPosition / run.duration
        return playbackState.value?.takeIf { it.id == id }?.realProgress
    }

    private fun heardProgress(id: PlayableId): Double? {
        val state = playbackState.value?.takeIf { it.id == id } ?: return null
        return state.heardPosition(latencyTracker.latencyState.value).coerceAtLeast(Duration.ZERO) / state.duration
    }

    private fun showPausedAt(id: PlayableId, duration: Duration, progress: Double, seekCount: Int) {
        if (duration == Duration.ZERO) return
        playbackState.value = InternalPlaybackState(
            id = id,
            duration = duration,
            position = duration * progress,
            seekCount = seekCount,
            isRunning = false,
        )
    }

    private suspend fun play(
        id: ClickTrackId,
        clickTrack: ClickTrack,
        atProgress: Double?,
        sounds: ClickSounds?,
        seekCount: Int,
        onHeard: () -> Unit,
    ) {
        withContext(playerDispatcher) {
            val duration = clickTrack.durationInTime

            if (duration == Duration.ZERO) {
                logger.logError(TAG, "Tried to play track with zero duration, exiting")
                return@withContext
            }

            val soundSourceProvider = SoundSourceProvider(MutableStateFlow(sounds))
            primitiveAudioPlayer.prepare(soundSourceProvider)

            val progress = atProgress ?: continuedProgress(id) ?: 0.0
            val startAt = duration * progress
            currentRun = Run(id, duration)

            clickTrack.play(
                startAt = startAt,
                reportProgress = {
                    onHeard()
                    playbackState.value = InternalPlaybackState(
                        id = id,
                        duration = duration,
                        position = it,
                        seekCount = seekCount,
                    )
                },
                soundSourceProvider = soundSourceProvider,
            )
        }
    }

    private suspend fun play(
        twoLayerPolyrhythm: TwoLayerPolyrhythm,
        atProgress: Double?,
        sounds: ClickSounds?,
        seekCount: Int,
        onHeard: () -> Unit,
    ) {
        withContext(playerDispatcher) {
            val duration = twoLayerPolyrhythm.durationInTime

            if (duration == Duration.ZERO) {
                logger.logError(TAG, "Tried to play polyrhythm with zero duration, exiting")
                return@withContext
            }

            val soundSourceProvider = SoundSourceProvider(MutableStateFlow(sounds))
            primitiveAudioPlayer.prepare(soundSourceProvider)

            val progress = atProgress ?: continuedProgress(TwoLayerPolyrhythmId) ?: 0.0
            val startAt = duration * progress
            currentRun = Run(TwoLayerPolyrhythmId, duration)

            twoLayerPolyrhythm.play(
                startAt = startAt,
                reportProgress = {
                    onHeard()
                    playbackState.value = InternalPlaybackState(
                        id = TwoLayerPolyrhythmId,
                        duration = duration,
                        position = it,
                        seekCount = seekCount,
                    )
                },
                soundSourceProvider = soundSourceProvider,
            )
        }
    }

    fun playbackState(): Flow<PlaybackState?> = externalPlaybackState

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    private val externalPlaybackState = pausedState
        .flatMapLatest { isPaused ->
            combine(
                playbackState,
                latencyTracker.latencyState
                    .map { LATENCY_RESOLUTION * (it / LATENCY_RESOLUTION).toInt() }
                    .distinctUntilChanged(),
                ::Pair,
            )
                .conflate()
                .map { (internalPlaybackState, latency) ->
                    if (!isPaused) {
                        delay(internalPlaybackState?.timeUntilHeard(latency) ?: latency)
                    }
                    internalPlaybackState?.toPlaybackState(latency, isPaused)
                }
        }
        .shareIn(GlobalScope, SharingStarted.Eagerly, 1)

    private suspend fun ClickTrack.play(startAt: Duration, reportProgress: (Duration) -> Unit, soundSourceProvider: SoundSourceProvider) {
        val durationInTime = durationInTime
        val startingAt = if (startAt >= durationInTime) {
            if (loop) Duration.ZERO else return
        } else {
            startAt
        }

        primitiveAudioPlayer.play(
            startingAt = startingAt,
            singleIterationDuration = durationInTime,
            playerEvents = toPlayerEvents()
                .loop(loop)
                .startingAt(startingAt),
            reportProgress = reportProgress,
            soundSourceProvider = soundSourceProvider,
        )
    }

    private suspend fun TwoLayerPolyrhythm.play(
        startAt: Duration,
        reportProgress: (Duration) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val durationInTime = durationInTime
        val startingAt = if (startAt >= durationInTime) {
            Duration.ZERO
        } else {
            startAt
        }

        primitiveAudioPlayer.play(
            startingAt = startingAt,
            singleIterationDuration = durationInTime,
            playerEvents = toPlayerEvents()
                .loop(true)
                .startingAt(startingAt),
            reportProgress = reportProgress,
            soundSourceProvider = soundSourceProvider,
        )
    }

    private fun soundsFlow(soundsId: ClickSoundsId?): Flow<ClickSounds?> {
        return if (soundsId != null) soundsById(soundsId) else userSelectedSounds.flow
    }

    private fun soundsById(soundsId: ClickSoundsId): Flow<ClickSounds?> {
        return when (soundsId) {
            is ClickSoundsId.Builtin -> flowOf(soundsId.value.sounds)
            is ClickSoundsId.Database -> clickSoundsRepository.getById(soundsId).map { it?.value }
        }
    }

    private fun InternalPlaybackState.toPlaybackState(latency: Duration, isPaused: Boolean) = PlaybackState(
        id = id,
        progress = PlayProgress(position = heardPosition(latency), isPaused = isPaused),
        seekCount = seekCount,
    )

    private class Run(val id: PlayableId, val duration: Duration)

    private class InternalPlaybackState(
        val id: PlayableId,
        val duration: Duration,
        val position: Duration,
        val seekCount: Int,
        val isRunning: Boolean = true,
    ) {
        private val emissionTime: PlayableProgressTimeMark = PlayableProgressTimeSource.markNow()

        val realPosition: Duration get() = if (isRunning) position + emissionTime.elapsedNow() else position

        val realProgress: Double get() = realPosition / duration

        fun timeUntilHeard(latency: Duration): Duration =
            if (isRunning) (latency - emissionTime.elapsedNow()).coerceAtLeast(Duration.ZERO) else latency

        fun heardPosition(latency: Duration): Duration = if (isRunning) realPosition - latency else position
    }

    private companion object Const {
        const val TAG = "Player"

        // Higher means lower precision when correcting UI for latency
        // Lower means higher precision but more progress bar jumps due to more frequent updates
        val LATENCY_RESOLUTION = 50.milliseconds
    }
}
