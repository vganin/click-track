package com.vsevolodganin.clicktrack.list

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_click_track_template
import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ClickTrackRemover
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.drawer.DrawerNavigation
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AssistedInject
class ClickTrackListViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val drawerNavigation: DrawerNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val newClickTrackNameSuggester: NewClickTrackNameSuggester,
    private val stringResolver: StringResolver,
    private val clickTrackRemover: ClickTrackRemover,
    private val playerServiceAccess: PlayerServiceAccess,
    private val userPreferences: UserPreferencesRepository,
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
            playback != null && playback.id == TwoLayerPolyrhythmId -> DockState.Polyrhythm(polyrhythm, playback.progress)
            else -> DockState.Metronome(
                bpm = bpm,
                timeSignature = timeSignature,
                accents = accents.fittedTo(timeSignature.noteCount),
                progress = playback?.takeIf { it.id is ClickTrackId.Builtin.Metronome }?.progress,
            )
        }
    }.stateIn(scope, SharingStarted.Eagerly, null)

    override val removedName: StateFlow<String?> = clickTrackRemover.lastRemoved
        .map { it?.name }
        .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        registerSaveStateFor(state)

        scope.launch {
            clickTrackRepository.getAll()
                .map { ClickTrackListState(items = it) }
                .collect { _state.value = it }
        }
    }

    override fun onAddClick() {
        scope.launch {
            val suggestedNewClickTrackName = newClickTrackNameSuggester.suggest(
                withContext(Dispatchers.Main) {
                    stringResolver.resolve(Res.string.general_unnamed_click_track_template)
                },
            )
            val newClickTrack = defaultNewClickTrack(suggestedNewClickTrackName)
            val newClickTrackId = clickTrackRepository.insert(newClickTrack)
            withContext(Dispatchers.Main) {
                navigation.pushIfUnique(ScreenConfiguration.EditClickTrack(id = newClickTrackId, isInitialEdit = true))
            }
        }
    }

    override fun onTrainingClick() = navigation.pushIfUnique(ScreenConfiguration.Training)

    override fun onItemClick(id: ClickTrackId.Database) = navigation.pushIfUnique(ScreenConfiguration.PlayClickTrack(id = id))

    override fun onItemTogglePlay(id: ClickTrackId.Database) {
        val progress = dock.value.progressOf(id)
        when {
            progress == null -> playerServiceAccess.start(id)
            progress.isPaused -> playerServiceAccess.resume()
            else -> playerServiceAccess.pause()
        }
    }

    override fun onItemRemove(id: ClickTrackId.Database) {
        if (dock.value.progressOf(id) != null) playerServiceAccess.stop()
        scope.launch {
            clickTrackRemover.remove(id)
        }
    }

    override fun onUndoRemove() {
        scope.launch {
            clickTrackRemover.undo()
        }
    }

    override fun onRemovedMessageDismiss() = clickTrackRemover.forget()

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

    override fun onItemMove(from: Int, to: Int) {
        _state.update {
            it.copy(items = it.items.move(from, to))
        }
    }

    override fun onItemMoveFinished() {
        clickTrackRepository.updateOrdering(_state.value.items.map(ClickTrackWithDatabaseId::id))
    }

    private fun defaultNewClickTrack(suggestedNewClickTrackName: String) = ClickTrack(
        name = suggestedNewClickTrackName,
        cues = listOf(DefaultCue),
        loop = true,
    )
}
