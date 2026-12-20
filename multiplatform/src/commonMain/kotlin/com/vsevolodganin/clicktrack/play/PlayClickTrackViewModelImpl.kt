package com.vsevolodganin.clicktrack.play

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.export.ExportWorkLauncher
import com.vsevolodganin.clicktrack.list.summary
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.pushIfUnique
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import com.vsevolodganin.clicktrack.utils.grabIf
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class PlayClickTrackViewModelImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val config: ScreenConfiguration.PlayClickTrack,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val playerServiceAccess: PlayerServiceAccess,
    private val exportWorkLauncher: ExportWorkLauncher,
) : PlayClickTrackViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            config: ScreenConfiguration.PlayClickTrack,
        ): PlayClickTrackViewModelImpl
    }

    private val scope = coroutineScope()

    override val state: StateFlow<PlayClickTrackState?> = combine(
        clickTrackRepository.getById(config.id).filterNotNull(),
        playerServiceAccess.playbackState(),
    ) { clickTrack, playbackState ->
        PlayClickTrackState(
            clickTrack = clickTrack,
            playProgress = grabIf(playbackState?.id == clickTrack.id) { playbackState?.progress },
        )
    }.stateIn(scope, SharingStarted.Eagerly, consumeSavedState())

    init {
        registerSaveStateFor(state)
    }

    override fun onBackClick() = navigation.pop()

    override fun onTogglePlayPause() {
        val state = state.value ?: return
        when {
            !state.isPlaying -> playerServiceAccess.start(config.id)
            state.isPaused -> playerServiceAccess.resume()
            else -> playerServiceAccess.pause()
        }
    }

    override fun onStopClick() = playerServiceAccess.stop()

    override fun onPreviousCueClick() {
        val state = state.value ?: return
        val position = state.playProgress?.realPosition ?: return
        val summary = state.clickTrack.value.summary()
        playerServiceAccess.start(config.id, summary.fractionOf(summary.previousCueStart(position)))
    }

    override fun onNextCueClick() {
        val state = state.value ?: return
        val position = state.playProgress?.realPosition ?: return
        val summary = state.clickTrack.value.summary()
        val nextCueStart = summary.nextCueStart(position) ?: return
        playerServiceAccess.start(config.id, summary.fractionOf(nextCueStart))
    }

    override fun onSeek(progress: Double) {
        playerServiceAccess.start(config.id, progress.coerceIn(0.0, 1.0))
    }

    override fun onToggleLoop() {
        val clickTrack = state.value?.clickTrack?.value ?: return
        scope.launch {
            clickTrackRepository.update(config.id, clickTrack.copy(loop = !clickTrack.loop))
        }
    }

    override fun onEditClick() = navigation.pushIfUnique(ScreenConfiguration.EditClickTrack(config.id, isInitialEdit = false))

    override fun onRemoveClick() {
        scope.launch {
            clickTrackRepository.remove(config.id)
            withContext(Dispatchers.Main) {
                navigation.pop()
            }
        }
    }

    override fun onExportClick() {
        scope.launch {
            exportWorkLauncher.launchExportToAudioFile(config.id)
        }
    }

    override fun onCancelExportClick() {
        scope.launch {
            exportWorkLauncher.stopExportToAudioFile(config.id)
        }
    }
}
