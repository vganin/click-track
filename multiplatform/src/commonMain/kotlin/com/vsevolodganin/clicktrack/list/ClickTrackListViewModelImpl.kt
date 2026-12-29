package com.vsevolodganin.clicktrack.list

import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.common.ItemSelection
import com.vsevolodganin.clicktrack.drawer.DrawerNavigation
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.share.ClickTrackSharing
import com.vsevolodganin.clicktrack.share.SharedFiles
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.collection.immutable.move
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.pushIfUnique
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@AssistedInject
class ClickTrackListViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val drawerNavigation: DrawerNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val clickTrackRemover: ClickTrackRemover,
    private val playerServiceAccess: PlayerServiceAccess,
    private val userPreferences: UserPreferencesRepository,
    private val sharing: ClickTrackSharing,
    private val sharedFiles: SharedFiles,
) : ClickTrackListViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): ClickTrackListViewModelImpl
    }

    private val scope = coroutineScope()
    private val _state: MutableStateFlow<ClickTrackListState> = MutableStateFlow(
        consumeSavedState() ?: ClickTrackListState(items = emptyList(), isLoading = true),
    )

    override val state: StateFlow<ClickTrackListState> = _state

    override val dock: StateFlow<DockState?> = combine(
        playerServiceAccess.playbackState(),
        clickTrackRepository.getAll(),
        userPreferences.polyrhythm.flow,
        combine(
            userPreferences.metronomeBpm.flow,
            userPreferences.metronomeTimeSignature.flow,
            userPreferences.metronomeBeatAccents.flow,
            ::Triple,
        ),
    ) { playback, clickTracks, polyrhythm, (bpm, timeSignature, accents) ->
        val playedClickTrack = clickTracks.firstOrNull { it.id == playback?.id }
        when {
            playback != null && playedClickTrack != null -> DockState.ClickTrack(playedClickTrack, playback.progress)
            playback != null && playback.id == TwoLayerPolyrhythmId -> DockState.Polyrhythm(
                polyrhythm,
                playback.progressIn(polyrhythm.durationInTime),
            )
            else -> DockState.Metronome(
                bpm = bpm,
                timeSignature = timeSignature,
                accents = accents.fittedTo(timeSignature.noteCount),
                progress = playback?.takeIf { it.id is ClickTrackId.Builtin.Metronome }?.progressIn(bpm.interval * timeSignature.noteCount),
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private class StackMove(val count: Int, val previousOrdering: List<ClickTrackId.Database>)

    private val lastStackMove = MutableStateFlow<StackMove?>(null)
    private var orderingBeforeMove: List<ClickTrackId.Database>? = null

    override val message: StateFlow<ClickTrackListMessage?> = combine(clickTrackRemover.lastRemoved, lastStackMove) { removed, move ->
        when {
            move != null -> ClickTrackListMessage.Moved(move.count)
            removed.isNotEmpty() -> ClickTrackListMessage.Removed(removed.map { it.name })
            else -> null
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    private val selection = ItemSelection(componentContext, ClickTrackId.Database.serializer())

    override val selectedIds: StateFlow<Set<ClickTrackId.Database>> = selection.selected
    override val stackLeadId: StateFlow<ClickTrackId.Database?> = selection.stackLead

    init {
        registerSaveStateFor(state)

        scope.launch {
            clickTrackRepository.getAll()
                .map { ClickTrackListState(items = it) }
                .collect { state ->
                    _state.value = state
                    selection.retain(state.items.map { it.id })
                }
        }
    }

    override fun onAddClick() = navigation.pushIfUnique(ScreenConfiguration.EditClickTrack(id = null))

    override fun onTrainingClick() = navigation.pushIfUnique(ScreenConfiguration.Training)

    override fun onAddFromFileClick() = sharedFiles.choose()

    override fun onItemClick(id: ClickTrackId.Database) = navigation.pushIfUnique(ScreenConfiguration.PlayClickTrack(id = id))

    override fun onItemTogglePlay(id: ClickTrackId.Database) {
        val progress = dock.value.progressOf(id)
        when {
            progress == null -> playerServiceAccess.start(id)
            progress.isPaused -> playerServiceAccess.resume()
            else -> playerServiceAccess.pause()
        }
    }

    override fun onItemRemove(id: ClickTrackId.Database) = remove(listOf(id))

    override fun onItemSelectionToggle(id: ClickTrackId.Database) = selection.toggle(id)

    override fun onSelectionToggleAll() = selection.toggleAll(_state.value.items.map { it.id })

    override fun onSelectionClose() = selection.clear()

    override fun onSelectionShare() {
        val ids = selection.selected.value
        selection.clear()
        scope.launch {
            sharing.share(ids)
        }
    }

    override fun onSelectionRemove() {
        remove(selection.selected.value)
        selection.clear()
    }

    private fun remove(ids: Collection<ClickTrackId.Database>) {
        if (ids.any { dock.value.progressOf(it) != null }) playerServiceAccess.stop()
        lastStackMove.value = null
        scope.launch {
            clickTrackRemover.remove(ids)
        }
    }

    override fun onMessageUndo() {
        val stackMove = lastStackMove.getAndUpdate { null }
        if (stackMove != null) {
            clickTrackRepository.updateOrdering(stackMove.previousOrdering)
        } else {
            scope.launch {
                clickTrackRemover.undo()
            }
        }
    }

    override fun onMessageDismiss() {
        lastStackMove.value = null
        clickTrackRemover.forget()
    }

    override fun onDockClick() {
        when (val dock = dock.value) {
            is DockState.ClickTrack -> onItemClick(dock.clickTrack.id)
            is DockState.Polyrhythm -> navigation.pushIfUnique(ScreenConfiguration.Polyrhythms)
            is DockState.Metronome -> navigation.pushIfUnique(ScreenConfiguration.Metronome)
            null -> Unit
        }
    }

    override fun onDockTogglePlay() {
        val dock = dock.value ?: return
        when {
            dock.progress?.isPaused == true -> playerServiceAccess.resume()
            dock is DockState.ClickTrack -> playerServiceAccess.pause()
            dock.progress != null -> playerServiceAccess.stop()
            else -> playerServiceAccess.start(ClickTrackId.Builtin.Metronome)
        }
    }

    override fun onDockStop() = playerServiceAccess.stop()

    override fun onMenuClick() = drawerNavigation.openDrawer()

    override fun onItemMoveStarted(id: ClickTrackId.Database) {
        orderingBeforeMove = ordering()
        selection.startMove(id)
    }

    override fun onItemMove(from: Int, to: Int) {
        _state.update { state ->
            state.copy(items = selection.move(state.items, from, to) { it.id })
        }
    }

    override fun onItemMoveFinished() {
        val previousOrdering = orderingBeforeMove
        orderingBeforeMove = null
        if (selection.stackLead.value != null) {
            onItemMove(0, 0)
            selection.finishMove()
            if (previousOrdering != null && previousOrdering != ordering()) {
                clickTrackRemover.forget()
                lastStackMove.value = StackMove(count = selection.selected.value.size, previousOrdering = previousOrdering)
            }
        }
        clickTrackRepository.updateOrdering(ordering())
    }

    private fun ordering() = _state.value.items.map(ClickTrackWithDatabaseId::id)
}
