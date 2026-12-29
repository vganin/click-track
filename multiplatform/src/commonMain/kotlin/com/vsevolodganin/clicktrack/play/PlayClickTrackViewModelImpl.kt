package com.vsevolodganin.clicktrack.play

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.common.copyName
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.CuePosition
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.previousCueIndex
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.share.ClickTrackSharing
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.pushIfUnique
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import com.vsevolodganin.clicktrack.utils.grabIf
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class PlayClickTrackViewModelImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val config: ScreenConfiguration.PlayClickTrack,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val clickTrackRemover: ClickTrackRemover,
    private val playerServiceAccess: PlayerServiceAccess,
    override val inAppExport: InAppExport,
    private val sharing: ClickTrackSharing,
    private val stringResolver: StringResolver,
) : PlayClickTrackViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            config: ScreenConfiguration.PlayClickTrack,
        ): PlayClickTrackViewModelImpl
    }

    private val scope = coroutineScope()

    private class PendingSeek(val position: Duration, val seekCount: Int)

    private val seekPosition = MutableStateFlow<Duration?>(null)
    private val pendingSeek = MutableStateFlow<PendingSeek?>(null)
    private val heardSeekCount = MutableStateFlow(0)

    override val state: StateFlow<PlayClickTrackState?> = combine(
        clickTrackRepository.getById(config.id).filterNotNull(),
        playerServiceAccess.playbackState(),
        seekPosition,
        pendingSeek,
    ) { clickTrack, playbackState, seekPosition, pendingSeek ->
        val progress = grabIf(playbackState?.id == clickTrack.id) { playbackState?.progress }
        PlayClickTrackState(
            clickTrack = clickTrack,
            playProgress = when {
                progress?.isPaused == false -> progress
                seekPosition != null -> PlayProgress(position = seekPosition, isPaused = true)
                else -> progress
            },
            pendingSeek = pendingSeek
                ?.takeIf { progress != null && playbackState != null && playbackState.seekCount < it.seekCount }
                ?.position,
        )
    }.stateIn(scope, SharingStarted.Eagerly, consumeSavedState())

    init {
        registerSaveStateFor(state)

        scope.launch {
            playerServiceAccess.playbackState().collect { playbackState ->
                heardSeekCount.value = playbackState?.seekCount ?: 0
                if (playbackState?.id != config.id) pendingSeek.value = null
                if (playbackState?.id == config.id && !playbackState.progress.isPaused) seekPosition.value = null
            }
        }
    }

    override fun onBackClick() = navigation.pop()

    override fun onTogglePlay() {
        val state = state.value ?: return
        val seekPosition = seekPosition.value
        when {
            state.isSounding -> playerServiceAccess.pause()
            seekPosition != null -> startAt(seekPosition)
            state.playProgress != null -> playerServiceAccess.resume()
            else -> playerServiceAccess.start(config.id)
        }
    }

    override fun onStop() {
        seekPosition.value = null
        if (isPlayed()) playerServiceAccess.stop()
    }

    override fun onSeek(position: Duration) {
        val state = state.value ?: return
        if (state.isSounding) {
            val seekCount = maxOf(heardSeekCount.value, pendingSeek.value?.seekCount ?: 0) + 1
            pendingSeek.value = PendingSeek(position, seekCount)
            startAt(position)
        } else {
            seekPosition.value = position
        }
    }

    override fun onPreviousCue() {
        val clickTrack = state.value?.clickTrack?.value ?: return
        val cue = currentCue() ?: return
        onSeek(clickTrack.startOfCue(cue.previousCueIndex()))
    }

    override fun onNextCue() {
        val clickTrack = state.value?.clickTrack?.value ?: return
        val nextIndex = clickTrack.nextCueIndex(currentCue()?.index ?: return) ?: return
        onSeek(clickTrack.startOfCue(nextIndex))
    }

    override fun onToggleLoop() {
        scope.launch {
            val clickTrack = clickTrackRepository.getById(config.id).first()?.value ?: return@launch
            clickTrackRepository.update(config.id, clickTrack.copy(loop = !clickTrack.loop))
        }
    }

    private fun startAt(position: Duration) {
        val duration = state.value?.clickTrack?.value?.durationInTime?.takeIf(Duration::isPositive) ?: return
        playerServiceAccess.start(config.id, position / duration)
    }

    private fun currentCue(): CuePosition? {
        val state = state.value ?: return null
        return state.clickTrack.value.cueAt(state.pendingSeek ?: state.playProgress?.realPosition ?: Duration.ZERO)
    }

    private fun isPlayed(): Boolean = state.value?.playProgress != null

    override fun onEditClick() = navigation.pushIfUnique(ScreenConfiguration.EditClickTrack(config.id))

    override fun onRemoveClick() {
        if (isPlayed()) playerServiceAccess.stop()
        scope.launch {
            clickTrackRemover.remove(listOf(config.id))
            withContext(Dispatchers.Main) {
                navigation.pop()
            }
        }
    }

    override fun onDuplicateClick() {
        val name = state.value?.clickTrack?.value?.name ?: return
        scope.launch {
            val copyId = clickTrackRepository.duplicate(config.id, stringResolver.copyName(name)) ?: return@launch
            withContext(Dispatchers.Main) {
                navigation.navigate { stack ->
                    stack - config + ScreenConfiguration.PlayClickTrack(copyId) + ScreenConfiguration.EditClickTrack(copyId)
                }
            }
        }
    }

    override fun onShareClick() {
        scope.launch {
            sharing.share(listOf(config.id))
        }
    }

    override fun onExportClick() {
        inAppExport.start(config.id)
        inAppExport.openSheet(config.id)
    }
}
