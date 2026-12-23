package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.player_service_notification_polyrhythm_title
import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.getString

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
    latencyTracker: LatencyTracker,
) : PlayerServiceAccess {

    @Serializable
    private data class State(
        val id: PlayableId,
        val startAtProgress: Double?,
        val soundsId: ClickSoundsId?,
        val isPaused: Boolean,
        val seekCount: Int = 0,
    )

    private val state = MutableStateFlow<State?>(null)

    init {
        initializePlayer()
        latencyTracker.start()
    }

    override fun start(
        id: PlayableId,
        atProgress: Double?,
        soundsId: ClickSoundsId?,
    ) {
        state.update { previous ->
            val seekCount = previous?.seekCount ?: 0
            State(id, atProgress, soundsId, isPaused = false, seekCount = if (atProgress == null) seekCount else seekCount + 1)
        }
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
        scope.apply {
            launch { interruptionComponent() }
            launch { nowPlayingComponent() }
            launch { remoteCommandsComponent() }
            launch { playbackComponent() }
        }
    }

    private suspend fun interruptionComponent() {
        audioSession.interruptions().collect {
            stop()
        }
    }

    private suspend fun nowPlayingComponent() {
        state.collectLatest { args ->
            if (args != null) {
                nowPlayingTitle(args.id)
                    .distinctUntilChanged()
                    .collectLatest { title ->
                        if (title != null) {
                            nowPlaying.show(title = title, isPaused = args.isPaused)
                        } else {
                            nowPlaying.hide()
                        }
                    }
            } else {
                nowPlaying.hide()
            }
        }
    }

    private fun nowPlayingTitle(id: PlayableId): Flow<String?> {
        return when (id) {
            is ClickTrackId.Builtin.ClickSoundsTest -> flowOf(null)
            is ClickTrackId -> playableContentProvider.clickTrackFlow(id)
                .filterNotNull()
                .map { it.name }
            TwoLayerPolyrhythmId -> playableContentProvider.twoLayerPolyrhythmFlow()
                .map { polyrhythm ->
                    getString(Res.string.player_service_notification_polyrhythm_title, polyrhythm.layer1, polyrhythm.layer2)
                }
        }
    }

    private suspend fun remoteCommandsComponent() {
        nowPlaying.handleCommands(
            onPlay = ::resume,
            onPause = ::pause,
            onTogglePlayPause = { state.update { it?.copy(isPaused = !it.isPaused) } },
            onStop = ::stop,
        )
    }

    private suspend fun playbackComponent() = coroutineScope {
        launch {
            state.map { it?.isPaused }.distinctUntilChanged().collectLatest { isPaused ->
                when (isPaused) {
                    true -> player.pause()
                    false -> player.resume()
                    null -> Unit
                }
            }
        }

        launch {
            fun State.toPlayerInput() = Player.Input(id, startAtProgress, soundsId, seekCount)

            state.map { it != null }.distinctUntilChanged().collectLatest { startPlay ->
                if (startPlay) {
                    audioSession.configure(mixWithOthers = userPreferences.ignoreAudioFocus.value)
                    player.play(
                        state
                            .filterNotNull()
                            .map(State::toPlayerInput)
                            .distinctUntilChanged(),
                    )
                }

                state.emit(null)
            }
        }
    }
}
