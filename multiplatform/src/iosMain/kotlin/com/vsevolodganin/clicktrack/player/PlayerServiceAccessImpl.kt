package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.fitted
import com.vsevolodganin.clicktrack.model.nearestPositionIn
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.previousCueIndex
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.uikit.keepAppRunning
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@SingleIn(PlayerServiceScope::class)
@ContributesBinding(PlayerServiceScope::class)
@Inject
class PlayerServiceAccessImpl(
    val scope: CoroutineScope,
    val player: Player,
    private val playableContentProvider: PlayableContentProvider,
    private val userPreferences: UserPreferencesRepository,
    private val audioSession: AudioSession,
    private val nowPlaying: NowPlaying,
    private val nowPlayingContentProvider: NowPlayingContentProvider,
    private val playbackActivity: PlaybackActivity,
    private val playbackDisplay: PlaybackDisplay,
    latencyTracker: LatencyTracker,
) : PlayerServiceAccess {

    @Serializable
    private data class State(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val isPaused: Boolean,
        val seekCount: Int = 0,
        val section: CueSection? = null,
        val continueCount: Int = 0,
    )

    private val state = MutableStateFlow<State?>(null)
    private var seekCount = 0
    private val isSessionActive = MutableStateFlow(false)

    init {
        initializePlayer()
        latencyTracker.start()
    }

    override fun start(
        id: PlayableId,
        atProgress: Double?,
        soundsId: ClickSoundsId?,
        section: CueSection?,
    ) {
        state.update { previous ->
            State(
                id = id,
                startAtProgress = atProgress,
                soundsId = soundsId,
                isPaused = false,
                seekCount = if (atProgress == null) previous?.seekCount ?: seekCount else ++seekCount,
                section = section,
                continueCount = previous?.continueCount ?: 0,
            )
        }
    }

    override fun changeSection(section: CueSection?) {
        state.update { it?.copy(section = section, startAtProgress = null) }
    }

    override fun continuePastVamp() {
        state.update { it?.copy(continueCount = it.continueCount + 1, startAtProgress = null) }
    }

    override fun pause() {
        state.update { it?.copy(isPaused = true) }
    }

    override fun resume() {
        state.update { it?.copy(isPaused = false) }
    }

    override fun stop() {
        state.value = null
    }

    override fun playbackState(): Flow<PlaybackState?> {
        return player.playbackState()
    }

    private fun initializePlayer() {
        handleRemoteCommands()
        scope.apply {
            launch { audioSession.followMixing(userPreferences.playsWithOtherAudioFlow) }
            launch { player.keepSelectedSoundsReady() }
            launch { interruptionComponent() }
            launch { pauseDisplayComponent() }
            launch { nowPlayingComponent() }
            launch { playbackComponent() }
        }
    }

    private suspend fun interruptionComponent() {
        merge(audioSession.interruptions(), audioSession.outputDisconnections(), audioSession.playbackFailures()).collect {
            pause()
        }
    }

    private suspend fun pauseDisplayComponent() {
        state.map { it != null && !it.isPaused }.distinctUntilChanged().drop(1).collectLatest { isPlaying ->
            if (!isPlaying) keepAppRunning("ShowPausedPlayback") { delay(PAUSE_DISPLAY_TIME) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun nowPlayingComponent() {
        state
            .map { state -> state?.let { NowPlayingItem(it.id, it.isPaused, it.section) } }
            .distinctUntilChanged()
            .flatMapLatest { item ->
                if (item == null) {
                    flowOf(null)
                } else {
                    nowPlayingContentProvider.content(item.id, item.isPaused, progressOf(item.id), item.section)
                }
            }
            .combine(isSessionActive) { content, isSessionActive -> content.takeIf { isSessionActive } }
            .combine(displaySettings(), ::Pair)
            .distinctUntilChanged()
            .collectLatest { (content, settings) ->
                if (content != null) {
                    playbackDisplay.show(content, content.toActivityState(), settings.controls)
                } else {
                    playbackDisplay.hide()
                }
            }
    }

    private fun displaySettings(): Flow<DisplaySettings> = combine(
        userPreferences.playbackControls.flow,
        playbackDisplay.isActivityAvailable,
        ::DisplaySettings,
    )

    private fun handleRemoteCommands() {
        playbackActivity.handleActions(::onActivityAction)
        nowPlaying.setCommandHandler(
            object : NowPlaying.CommandHandler {
                override fun onPlay() = resume()

                override fun onPause() = pause()

                override fun onTogglePlayPause() = togglePause()

                override fun onStop() = stop()

                override fun onPreviousCue() = seekToPreviousCue()

                override fun onNextCue() = seekToNextCue()

                override fun onSeek(position: Duration) = seekInClickTrack { clickTrack, _, section ->
                    clickTrack.nearestPositionIn(section, position)
                }
            },
        )
    }

    private fun onActivityAction(action: PlayingNowAction) {
        if (state.value == null) {
            playbackDisplay.hide()
            return
        }
        when (action) {
            PlayingNowAction.PREVIOUS_CUE -> seekToPreviousCue()
            PlayingNowAction.NEXT_CUE -> seekToNextCue()
            PlayingNowAction.SLOWER -> userPreferences.changeTempo(state.value?.id, -PLAYING_NOW_TEMPO_STEP)
            PlayingNowAction.FASTER -> userPreferences.changeTempo(state.value?.id, PLAYING_NOW_TEMPO_STEP)
            PlayingNowAction.PAUSE, PlayingNowAction.RESUME -> togglePause()
            PlayingNowAction.STOP -> stop()
        }
    }

    private fun seekToPreviousCue() = seekInClickTrack { clickTrack, position, section ->
        clickTrack.cueAt(position)?.previousCueIndex(section)?.let(clickTrack::startOfCue)
    }

    private fun seekToNextCue() = seekInClickTrack { clickTrack, position, section ->
        clickTrack.cueAt(position)?.let { clickTrack.nextCueIndex(it.index, section) }?.let(clickTrack::startOfCue)
    }

    private fun togglePause() {
        state.update { it?.copy(isPaused = !it.isPaused) }
    }

    private fun seekInClickTrack(selectPosition: (ClickTrack, currentPosition: Duration, CueSection?) -> Duration?) {
        val id = state.value?.id as? ClickTrackId ?: return
        scope.launch {
            val clickTrack = playableContentProvider.clickTrackFlow(id).first() ?: return@launch
            val duration = clickTrack.durationInTime.takeIf(Duration::isPositive) ?: return@launch
            val currentPosition = progressOf(id).first()?.realPosition ?: return@launch
            val position = selectPosition(clickTrack, currentPosition, clickTrack.fitted(state.value?.section)) ?: return@launch
            state.update { current ->
                if (current?.id == id) {
                    current.copy(
                        startAtProgress = (position / duration).coerceIn(0.0, MAX_SEEK_PROGRESS),
                        seekCount = ++seekCount,
                    )
                } else {
                    current
                }
            }
        }
    }

    private fun progressOf(id: PlayableId): Flow<PlayProgress?> {
        return player.playbackState().map { playbackState -> playbackState?.takeIf { it.id == id }?.progress }
    }

    private suspend fun playbackComponent() = coroutineScope {
        launch {
            fun State.toPlayerInput() = Player.Input(id, startAtProgress, soundsId, seekCount, isPaused, section, continueCount)

            state.map { it != null }.distinctUntilChanged().collectLatest { startPlay ->
                if (startPlay) {
                    audioSession.activate(AudioSession.User.PLAYER)
                    isSessionActive.value = true
                    player.play(
                        state
                            .filterNotNull()
                            .map(State::toPlayerInput)
                            .distinctUntilChanged(),
                    )
                }

                audioSession.deactivate(AudioSession.User.PLAYER)
                isSessionActive.value = false
                state.emit(null)
            }
        }
    }

    private data class NowPlayingItem(val id: PlayableId, val isPaused: Boolean, val section: CueSection?)

    private data class DisplaySettings(
        val controls: PlaybackControls,
        val isActivityAvailable: Boolean,
    )

    private companion object {
        const val MAX_SEEK_PROGRESS = 0.999
        val PAUSE_DISPLAY_TIME = 3.seconds
    }
}
