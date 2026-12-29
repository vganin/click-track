package com.vsevolodganin.clicktrack.play

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.CuePosition
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.cueAt
import com.vsevolodganin.clicktrack.model.fitted
import com.vsevolodganin.clicktrack.model.nearestPositionIn
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.previousCueIndex
import com.vsevolodganin.clicktrack.model.rangeOf
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.player.PlaybackState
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
import kotlinx.coroutines.flow.update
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

    private data class Choices(
        val seekPosition: Duration?,
        val pendingSeek: PendingSeek?,
        val section: CueSection?,
        val pendingContinueCount: Int,
    )

    private val seekPosition = MutableStateFlow<Duration?>(null)
    private val pendingSeek = MutableStateFlow<PendingSeek?>(null)
    private val heardSeekCount = MutableStateFlow(0)
    private val savedState: PlayClickTrackState? = consumeSavedState()
    private val section = MutableStateFlow(savedState?.section)
    private val pendingContinueCount = MutableStateFlow(0)
    private var heardContinueCount = 0
    private var isSectionChangePending = false
    private var isPlayedByPlayer = false

    override val state: StateFlow<PlayClickTrackState?> = combine(
        clickTrackRepository.getById(config.id).filterNotNull(),
        playerServiceAccess.playbackState(),
        combine(seekPosition, pendingSeek, section, pendingContinueCount, ::Choices),
    ) { clickTrack, playbackState, (seekPosition, pendingSeek, section, pendingContinueCount) ->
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
            section = clickTrack.value.fitted(section),
            heldCueIndex = playbackState?.heldCueIndex
                ?.takeIf { progress?.isPaused == false && playbackState.continueCount >= pendingContinueCount },
        )
    }.stateIn(scope, SharingStarted.Eagerly, savedState)

    init {
        registerSaveStateFor(state)

        scope.launch {
            playerServiceAccess.playbackState().collect { playbackState ->
                isPlayedByPlayer = playbackState?.id == config.id
                heardSeekCount.value = playbackState?.seekCount ?: 0
                heardContinueCount = playbackState?.continueCount ?: 0
                if (playbackState?.id != config.id) {
                    pendingSeek.value = null
                    pendingContinueCount.value = 0
                }
                if (playbackState?.id == config.id && !playbackState.progress.isPaused) seekPosition.value = null
                followSection(playbackState)
            }
        }
    }

    private fun followSection(playbackState: PlaybackState?) {
        if (playbackState?.id != config.id) {
            isSectionChangePending = false
        } else if (!isSectionChangePending || playbackState.section == section.value) {
            isSectionChangePending = false
            section.value = playbackState.section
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
            else -> playerServiceAccess.start(config.id, section = state.section)
        }
    }

    override fun onStop() {
        seekPosition.value = null
        if (isPlayed()) playerServiceAccess.stop()
    }

    override fun onSeek(position: Duration) {
        val state = state.value ?: return
        seekTo(state.clickTrack.value.nearestPositionIn(state.section, position), state)
    }

    private fun seekTo(position: Duration, state: PlayClickTrackState) {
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
        onSeek(clickTrack.startOfCue(cue.previousCueIndex(state.value?.section)))
    }

    override fun onNextCue() {
        val clickTrack = state.value?.clickTrack?.value ?: return
        val nextIndex = clickTrack.nextCueIndex(currentCue()?.index ?: return, state.value?.section) ?: return
        onSeek(clickTrack.startOfCue(nextIndex))
    }

    override fun onLoopChange(isLooped: Boolean) {
        if (state.value?.section != null) onSectionChange(null)
        scope.launch {
            val clickTrack = clickTrackRepository.getById(config.id).first()?.value ?: return@launch
            if (clickTrack.loop != isLooped) clickTrackRepository.update(config.id, clickTrack.copy(loop = isLooped))
        }
    }

    override fun onSectionChange(section: CueSection?) {
        val state = state.value ?: return
        val clickTrack = state.clickTrack.value
        this.section.value = section
        seekPosition.update { position -> position?.takeIf { it in clickTrack.rangeOf(clickTrack.fitted(section)) } }
        pendingSeek.value = null
        if (isPlayedByPlayer) {
            isSectionChangePending = true
            playerServiceAccess.changeSection(section)
        }
    }

    override fun onContinue() {
        if (state.value?.heldCueIndex == null) return
        pendingContinueCount.value = heardContinueCount + 1
        playerServiceAccess.continuePastVamp()
    }

    private fun startAt(position: Duration) {
        val state = state.value ?: return
        val duration = state.clickTrack.value.durationInTime.takeIf(Duration::isPositive) ?: return
        playerServiceAccess.start(config.id, position / duration, section = state.section)
    }

    private fun currentCue(): CuePosition? {
        val state = state.value ?: return null
        return state.clickTrack.value.cueAt(state.pendingSeek ?: state.playProgress?.realPosition ?: state.idlePosition)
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
