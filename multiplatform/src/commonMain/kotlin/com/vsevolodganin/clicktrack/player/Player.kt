package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeMark
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeSource
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.fitted
import com.vsevolodganin.clicktrack.model.lastPosition
import com.vsevolodganin.clicktrack.model.rangeOf
import com.vsevolodganin.clicktrack.primitiveaudio.PlaybackSegment
import com.vsevolodganin.clicktrack.primitiveaudio.PlayedPosition
import com.vsevolodganin.clicktrack.primitiveaudio.PrimitiveAudioPlayer
import com.vsevolodganin.clicktrack.primitiveaudio.repeated
import com.vsevolodganin.clicktrack.soundlibrary.SoundSourceProvider
import com.vsevolodganin.clicktrack.soundlibrary.UserSelectedSounds
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@SingleIn(PlayerServiceScope::class)
@Inject
class Player(
    private val playerDispatcher: PlayerDispatcher,
    private val primitiveAudioPlayer: PrimitiveAudioPlayer,
    private val clickSoundsRepository: ClickSoundsRepository,
    private val playableContentProvider: PlayableContentProvider,
    private val userSelectedSounds: UserSelectedSounds,
    private val userPreferences: UserPreferencesRepository,
    private val latencyTracker: LatencyTracker,
    private val logger: Logger,
) {
    data class Input(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val seekCount: Int = 0,
        val isPaused: Boolean = false,
        val section: CueSection? = null,
        val continueCount: Int = 0,
    )

    private val playbackState = MutableStateFlow<InternalPlaybackState?>(null)
    private val pausedState = MutableStateFlow(false)
    private var currentRun: Run? = null
    private var currentStart = Any()
    private var releasedCueIndex: Int? = null
    private var handledContinueCount = 0

    suspend fun play(input: Flow<Input>) {
        try {
            withContext(playerDispatcher) {
                var playback: Job? = null
                var previous: Input? = null
                input.collect { next ->
                    if (next != previous?.copy(isPaused = next.isPaused)) {
                        playback?.cancelAndJoin()
                        pausedState.value = next.isPaused
                        playback = launch { playInput(next, onEnd = { this@withContext.cancel() }) }
                    } else {
                        pausedState.value = next.isPaused
                    }
                    previous = next
                }
            }
        } catch (_: CancellationException) {
            // Cancelling from inside means normal playback end, hence ignore
        } finally {
            primitiveAudioPlayer.stop()
            playbackState.value = null
        }
    }

    suspend fun keepSelectedSoundsReady() {
        userSelectedSounds.flow.collect { sounds ->
            withContext(playerDispatcher) {
                primitiveAudioPlayer.prepare(SoundSourceProvider(MutableStateFlow(sounds)))
            }
        }
    }

    private suspend fun playInput(input: Input, onEnd: () -> Unit) {
        val id = input.id
        val soundsFlow = soundsFlow(input.soundsId).distinctUntilChanged()
        when (id) {
            is ClickTrackId -> {
                combine(playableContentProvider.clickTrackFlow(id), soundsFlow, ::Pair)
                    .withIndex()
                    .collectLatest inner@{ (index, content) ->
                        val (clickTrack, sounds) = content
                        if (clickTrack == null) {
                            if (id is ClickTrackId.Opened) onEnd()
                            return@inner
                        }
                        val section = clickTrack.fitted(input.section)
                        if (index == 0) updateReleasedCue(input, clickTrack)
                        pausable(
                            id = id,
                            duration = clickTrack.durationInTime,
                            startAt = if (index == 0) input.startAtProgress else null,
                            seekCount = input.seekCount,
                            loop = section?.let { Loop(it, clickTrack.rangeOf(it)) },
                        ) { progress, onHeard ->
                            play(id, clickTrack, section, progress, sounds, input.seekCount, onHeard)
                            onEnd()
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
                            onEnd()
                        }
                    }
            }
        }
    }

    private fun updateReleasedCue(input: Input, clickTrack: ClickTrack) {
        val state = playbackState.value?.takeIf { it.id == input.id }
        if (state == null || input.startAtProgress != null) {
            releasedCueIndex = null
        } else if (input.continueCount != handledContinueCount) {
            releasedCueIndex = clickTrack.cueAt(state.playedPosition)?.index
        }
        handledContinueCount = input.continueCount
    }

    private suspend inline fun pausable(
        id: PlayableId,
        duration: Duration,
        startAt: Double?,
        seekCount: Int,
        loop: Loop? = null,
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
                savedProgress?.let { showPausedAt(id, duration, loop.fit(it, duration), seekCount, loop) }
            }
        }
    }

    private fun continuedProgress(id: PlayableId): Double? {
        val run = currentRun?.takeIf { it.id == id }
        val playingPosition = primitiveAudioPlayer.playingPosition()
        if (run != null && playingPosition != null) return run.progressAt(playingPosition)
        val state = playbackState.value?.takeIf { it.id == id } ?: return null
        return if (state.realPosition.isNegative()) COUNT_IN_START else state.realPosition / state.duration
    }

    private fun heardProgress(id: PlayableId): Double? {
        val state = playbackState.value?.takeIf { it.id == id } ?: return null
        return state.heardPosition(latencyTracker.latencyState.value).coerceAtLeast(Duration.ZERO) / state.duration
    }

    private fun Loop?.fit(progress: Double, duration: Duration): Double =
        if (this == null || duration * progress in this) progress else range.start / duration

    private fun showPausedAt(id: PlayableId, duration: Duration, progress: Double, seekCount: Int, loop: Loop?) =
        showWaitingAt(id, duration, duration * progress, seekCount, loop, isPaused = true)

    private fun showWaitingAt(id: PlayableId, duration: Duration, position: Duration, seekCount: Int, loop: Loop?, isPaused: Boolean) {
        if (duration == Duration.ZERO) return
        currentStart = Any()
        playbackState.value = InternalPlaybackState(
            id = id,
            duration = duration,
            position = position,
            seekCount = seekCount,
            start = currentStart,
            stage = if (isPaused) Stage.PAUSED else Stage.WAITING,
            continueCount = handledContinueCount,
            loop = loop,
        )
    }

    private fun startPosition(
        id: PlayableId,
        duration: Duration,
        atProgress: Double?,
        seekCount: Int,
        countInDuration: Duration = Duration.ZERO,
        loop: Loop? = null,
    ): Duration {
        val continuedProgress = if (atProgress == null && !isPlayingOutside(loop, id, duration)) continuedProgress(id) else null
        val progress = loop.fit(continuedProgress ?: atProgress ?: 0.0, duration)
        val position = when {
            progress < 0.0 -> countInDuration * progress
            progress == 0.0 && continuedProgress == null -> -countInDuration
            else -> duration * progress
        }
        if (continuedProgress == null) showWaitingAt(id, duration, position, seekCount, loop, isPaused = false)
        return position
    }

    private fun isPlayingOutside(loop: Loop?, id: PlayableId, duration: Duration): Boolean {
        val progress = playbackState.value?.takeIf { it.id == id }?.let { it.realPosition / it.duration }
        return loop != null && progress != null && duration * progress !in loop
    }

    private fun showPlayingAt(id: PlayableId, duration: Duration, played: PlayedPosition, seekCount: Int, loop: Loop? = null) {
        val isStarting = playbackState.value?.stage == Stage.WAITING
        playbackState.value = InternalPlaybackState(
            id = id,
            duration = duration,
            position = played.position,
            seekCount = seekCount,
            start = currentStart,
            stage = if (isStarting) Stage.STARTING else Stage.RUNNING,
            continueCount = handledContinueCount,
            segment = played.segment,
            loop = loop,
        )
    }

    private suspend fun play(
        id: ClickTrackId,
        clickTrack: ClickTrack,
        section: CueSection?,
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

            val loop = section?.let { Loop(it, clickTrack.rangeOf(it)) }
            val countIn = if (id is ClickTrackId.Database) clickTrack.countInEvents(userPreferences.countInBars.value) else emptyList()
            val countInDuration = countIn.duration
            val startAt = startPosition(id, duration, atProgress, seekCount, countInDuration, loop)
            currentRun = Run(id, duration, countInDuration)

            clickTrack.play(
                section = section,
                startAt = startAt,
                countIn = countIn,
                reportProgress = {
                    onHeard()
                    showPlayingAt(id, duration, it, seekCount, loop)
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

            val startAt = startPosition(TwoLayerPolyrhythmId, duration, atProgress, seekCount)
            currentRun = Run(TwoLayerPolyrhythmId, duration)

            twoLayerPolyrhythm.play(
                startAt = startAt,
                reportProgress = {
                    onHeard()
                    showPlayingAt(TwoLayerPolyrhythmId, duration, it, seekCount)
                },
                soundSourceProvider = soundSourceProvider,
            )
        }
    }

    fun playbackState(): Flow<PlaybackState?> = externalPlaybackState

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    private val externalPlaybackState = playbackState
        .map { it?.start }
        .distinctUntilChanged()
        .flatMapLatest { start ->
            combine(
                playbackState.filter { it?.start == start },
                latencyTracker.latencyState
                    .map { LATENCY_RESOLUTION * (it / LATENCY_RESOLUTION).toInt() }
                    .distinctUntilChanged(),
                ::Pair,
            )
                .conflate()
                .map { (internalPlaybackState, latency) ->
                    internalPlaybackState?.let {
                        delay(it.timeUntilHeard(latency))
                        it.toPlaybackState(latency)
                    }
                }
        }
        .shareIn(GlobalScope, SharingStarted.Eagerly, 1)

    private suspend fun ClickTrack.play(
        section: CueSection?,
        startAt: Duration,
        countIn: List<PlayerEvent>,
        reportProgress: (PlayedPosition) -> Unit,
        soundSourceProvider: SoundSourceProvider,
    ) {
        val range = rangeOf(section)
        val isLooped = loop || section != null
        val startingAt = if (startAt >= range.endExclusive) {
            if (isLooped) range.start else return
        } else {
            startAt
        }
        val path = playbackPath(startingAt, section, releasedCueIndex, countIn)
        val firstSegment = path.segments.first()

        primitiveAudioPlayer.play(
            startingAt = startingAt,
            segments = path.segments,
            playerEvents = path.events,
            reportProgress = { played ->
                if (played.segment !== firstSegment) releasedCueIndex = null
                reportProgress(played)
            },
            soundSourceProvider = soundSourceProvider,
        )
    }

    private suspend fun TwoLayerPolyrhythm.play(
        startAt: Duration,
        reportProgress: (PlayedPosition) -> Unit,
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
            segments = PlaybackSegment(Duration.ZERO..<durationInTime).repeated(),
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

    private fun InternalPlaybackState.toPlaybackState(latency: Duration) = PlaybackState(
        id = id,
        progress = when (stage) {
            Stage.PAUSED -> PlayProgress(position = position, isPaused = true)
            Stage.WAITING -> PlayProgress(position = position - MAX_WAITING_TIME, notBefore = position)
            Stage.STARTING -> PlayProgress(position = realPosition - latency, notBefore = position, notAfter = lastPosition)
            Stage.RUNNING -> PlayProgress(position = realPosition - latency, notAfter = lastPosition)
        },
        seekCount = seekCount,
        duration = duration,
        section = loop?.section,
        heldCueIndex = segment?.heldCueIndex,
        continueCount = continueCount,
    )

    private class Loop(val section: CueSection, val range: OpenEndRange<Duration>) {
        operator fun contains(position: Duration): Boolean = position in range || (position.isNegative() && range.start == Duration.ZERO)
    }

    private class Run(val id: PlayableId, val duration: Duration, private val countInDuration: Duration = Duration.ZERO) {
        fun progressAt(position: Duration): Double = position / if (position.isNegative()) countInDuration else duration
    }

    private enum class Stage { PAUSED, WAITING, STARTING, RUNNING }

    private class InternalPlaybackState(
        val id: PlayableId,
        val duration: Duration,
        val position: Duration,
        val seekCount: Int,
        val start: Any,
        val stage: Stage,
        val loop: Loop?,
        val continueCount: Int,
        val segment: PlaybackSegment? = null,
    ) {
        private val emissionTime: PlayableProgressTimeMark = PlayableProgressTimeSource.markNow()

        private val isSounding get() = stage == Stage.STARTING || stage == Stage.RUNNING

        val realPosition: Duration get() = if (isSounding) position + emissionTime.elapsedNow() else position

        val playedPosition: Duration get() = segment?.let { realPosition.coerceAtMost(it.range.lastPosition) } ?: realPosition

        val lastPosition: Duration? get() = segment?.takeIf { loop != null || it.heldCueIndex != null }?.range?.lastPosition

        fun timeUntilHeard(latency: Duration): Duration =
            if (stage == Stage.RUNNING) (latency - emissionTime.elapsedNow()).coerceAtLeast(Duration.ZERO) else Duration.ZERO

        fun heardPosition(latency: Duration): Duration = when (stage) {
            Stage.PAUSED, Stage.WAITING -> position
            Stage.STARTING -> (realPosition - latency).coerceAtLeast(position)
            Stage.RUNNING -> realPosition - latency
        }
    }

    private companion object Const {
        const val TAG = "Player"

        const val COUNT_IN_START = -1.0

        // Higher means lower precision when correcting UI for latency
        // Lower means higher precision but more progress bar jumps due to more frequent updates
        val LATENCY_RESOLUTION = 50.milliseconds

        val MAX_WAITING_TIME = 10.seconds
    }
}
