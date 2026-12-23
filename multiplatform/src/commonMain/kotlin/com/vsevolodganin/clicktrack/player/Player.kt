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
import com.vsevolodganin.clicktrack.utils.grabIf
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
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

    suspend fun play(input: Flow<Input>) {
        try {
            coroutineScope {
                input.collectLatest { input ->
                    play(input.id, input.startAtProgress, input.soundsId)
                }
            }
        } catch (_: CancellationException) {
            // Cancelling from inside means normal playback end, hence ignore
        } finally {
            playbackState.value = null
        }
    }

    fun pause() {
        pausedState.value = true
    }

    fun resume() {
        pausedState.value = false
    }

    private suspend fun CoroutineScope.play(id: PlayableId, startAtProgress: Double?, soundsId: ClickSoundsId?) {
        val soundsFlow = soundsFlow(soundsId).distinctUntilChanged()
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
                            startAt = if (index == 0) startAtProgress else null,
                        ) { progress ->
                            play(id, clickTrack, progress, sounds)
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
                            startAt = if (index == 0) startAtProgress else null,
                        ) { progress ->
                            play(polyrhythm, progress, sounds)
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
        crossinline play: suspend (startAt: Double?) -> Unit,
    ) {
        var savedProgress: Double? = startAt
        var isSeekPending = startAt != null
        pausedState.collectLatest { isPaused ->
            if (!isPaused) {
                isSeekPending = false
                play(savedProgress)
            } else {
                if (!isSeekPending) {
                    savedProgress = heardProgress(id)
                }
                savedProgress?.let { showPausedAt(id, duration, it) }
            }
        }
    }

    private fun heardProgress(id: PlayableId): Double? {
        val state = playbackState.value?.takeIf { it.id == id } ?: return null
        return state.heardPosition(latencyTracker.latencyState.value).coerceAtLeast(Duration.ZERO) / state.duration
    }

    private fun showPausedAt(id: PlayableId, duration: Duration, progress: Double) {
        if (duration == Duration.ZERO) return
        playbackState.value = InternalPlaybackState(
            id = id,
            duration = duration,
            position = duration * progress,
            isRunning = false,
        )
    }

    private suspend fun play(id: ClickTrackId, clickTrack: ClickTrack, atProgress: Double?, sounds: ClickSounds?) {
        withContext(playerDispatcher) {
            val duration = clickTrack.durationInTime

            if (duration == Duration.ZERO) {
                logger.logError(TAG, "Tried to play track with zero duration, exiting")
                return@withContext
            }

            val currentPlayback = playbackState.value
            val progress = atProgress
                ?: grabIf(id == currentPlayback?.id) { currentPlayback?.realProgress }
                ?: 0.0
            val startAt = duration * progress

            clickTrack.play(
                startAt = startAt,
                reportProgress = {
                    playbackState.value = InternalPlaybackState(
                        id = id,
                        duration = duration,
                        position = it,
                    )
                },
                soundSourceProvider = SoundSourceProvider(MutableStateFlow(sounds)),
            )
        }
    }

    private suspend fun play(twoLayerPolyrhythm: TwoLayerPolyrhythm, atProgress: Double?, sounds: ClickSounds?) {
        withContext(playerDispatcher) {
            val duration = twoLayerPolyrhythm.durationInTime

            if (duration == Duration.ZERO) {
                logger.logError(TAG, "Tried to play polyrhythm with zero duration, exiting")
                return@withContext
            }

            val currentPlayback = playbackState.value
            val progress = atProgress
                ?: grabIf(TwoLayerPolyrhythmId == currentPlayback?.id) { currentPlayback?.realProgress }
                ?: 0.0
            val startAt = duration * progress

            twoLayerPolyrhythm.play(
                startAt = startAt,
                reportProgress = {
                    playbackState.value = InternalPlaybackState(
                        id = TwoLayerPolyrhythmId,
                        duration = duration,
                        position = it,
                    )
                },
                soundSourceProvider = SoundSourceProvider(MutableStateFlow(sounds)),
            )
        }
    }

    fun playbackState(): Flow<PlaybackState?> = externalPlaybackState

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    private val externalPlaybackState = combine(
        playbackState,
        pausedState,
        latencyTracker.latencyState
            .map { LATENCY_RESOLUTION * (it / LATENCY_RESOLUTION).toInt() }
            .distinctUntilChanged(),
    ) { internalPlaybackState, isPaused, latency -> Triple(internalPlaybackState, isPaused, latency) }
        .mapLatest { (internalPlaybackState, isPaused, latency) ->
            if (!isPaused) {
                delay(latency)
            }

            internalPlaybackState ?: return@mapLatest null

            PlaybackState(
                id = internalPlaybackState.id,
                progress = PlayProgress(
                    position = internalPlaybackState.heardPosition(latency),
                    isPaused = isPaused,
                ),
            )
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

    private class InternalPlaybackState(
        val id: PlayableId,
        val duration: Duration,
        val position: Duration,
        val isRunning: Boolean = true,
    ) {
        private val emissionTime: PlayableProgressTimeMark = PlayableProgressTimeSource.markNow()

        val realPosition: Duration get() = if (isRunning) position + emissionTime.elapsedNow() else position

        val realProgress: Double get() = realPosition / duration

        fun heardPosition(latency: Duration): Duration = if (isRunning) realPosition - latency else position
    }

    private companion object Const {
        const val TAG = "Player"

        // Higher means lower precision when correcting UI for latency
        // Lower means higher precision but more progress bar jumps due to more frequent updates
        val LATENCY_RESOLUTION = 50.milliseconds
    }
}
