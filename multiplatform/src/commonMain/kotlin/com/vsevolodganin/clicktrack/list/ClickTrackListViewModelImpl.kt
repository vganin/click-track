package com.vsevolodganin.clicktrack.list

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_duplicate_name_template
import clicktrack.multiplatform.generated.resources.general_unnamed_click_track_template
import com.arkivanov.decompose.ComponentContext
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.drawer.DrawerNavigation
import com.vsevolodganin.clicktrack.export.ExportWorkLauncher
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.player.PlaybackState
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
import kotlinx.coroutines.flow.Flow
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
    private val userPreferences: UserPreferencesRepository,
    private val playerServiceAccess: PlayerServiceAccess,
    private val exportWorkLauncher: ExportWorkLauncher,
) : ClickTrackListViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): ClickTrackListViewModelImpl
    }

    private val scope = coroutineScope()
    private val initialState: ClickTrackListState? = consumeSavedState()
    private val items = MutableStateFlow(initialState?.items ?: emptyList())
    private val playback: Flow<PlaybackState?> = playerServiceAccess.playbackState().map { playbackState ->
        playbackState?.takeIf { it.id is ClickTrackId.Database || it.id is ClickTrackId.Builtin.Metronome }
    }

    private var removedItem: RemovedItem? = null
    private var modeBeforeHiding: MetronomeShortcutMode = MetronomeShortcutMode.EXPANDED

    override val state: StateFlow<ClickTrackListState> = combine(
        items,
        metronomeShortcut(),
        playback,
        ::ClickTrackListState,
    ).stateIn(scope, SharingStarted.Eagerly, initialState ?: ClickTrackListState(emptyList()))

    init {
        registerSaveStateFor(state)

        scope.launch {
            clickTrackRepository.getAll().collect { items.value = it }
        }
    }

    private fun metronomeShortcut(): Flow<MetronomeShortcutState> {
        val settings = combine(
            userPreferences.metronomeBpm.flow,
            userPreferences.metronomeTimeSignature.flow,
            userPreferences.metronomeBeatAccents.flow,
        ) { bpm, timeSignature, accents -> Triple(bpm, timeSignature, accents) }

        return combine(
            userPreferences.metronomeShortcut.flow,
            settings,
            playback,
        ) { mode, (bpm, timeSignature, accents), playback ->
            MetronomeShortcutState(
                mode = mode,
                bpm = bpm,
                timeSignature = timeSignature,
                accents = accents.fittedTo(timeSignature.noteCount),
                progress = playback?.takeIf { it.id is ClickTrackId.Builtin.Metronome }?.progress,
            )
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

    override fun onItemClick(id: ClickTrackId.Database) = navigation.pushIfUnique(ScreenConfiguration.PlayClickTrack(id = id))

    override fun onItemTogglePlay(id: ClickTrackId.Database) {
        val playback = state.value.playback
        when {
            playback?.id != id -> playerServiceAccess.start(id)
            playback.progress.isPaused -> playerServiceAccess.resume()
            else -> playerServiceAccess.pause()
        }
    }

    override fun onItemEdit(id: ClickTrackId.Database) {
        navigation.pushIfUnique(ScreenConfiguration.EditClickTrack(id = id, isInitialEdit = false))
    }

    override fun onItemDuplicate(id: ClickTrackId.Database) {
        val original = items.value.firstOrNull { it.id == id } ?: return
        scope.launch {
            val template = withContext(Dispatchers.Main) {
                stringResolver.resolve(Res.string.click_track_list_duplicate_name_template)
            }
            val copy = original.value.copy(name = template.replace("%1\$s", original.value.name))
            val copyId = clickTrackRepository.insert(copy)
            val ordering = items.value.map { it.id }.filter { it != copyId }.toMutableList()
            ordering.add(ordering.indexOf(id) + 1, copyId)
            clickTrackRepository.updateOrdering(ordering)
        }
    }

    override fun onItemExport(id: ClickTrackId.Database) {
        scope.launch {
            exportWorkLauncher.launchExportToAudioFile(id)
        }
    }

    override fun onItemExportCancel(id: ClickTrackId.Database) {
        scope.launch {
            exportWorkLauncher.stopExportToAudioFile(id)
        }
    }

    override fun onItemRemove(id: ClickTrackId.Database) {
        val index = items.value.indexOfFirst { it.id == id }
        if (index < 0) return
        removedItem = RemovedItem(items.value[index].value, index)
        if (state.value.playback?.id == id) playerServiceAccess.stop()
        items.update { it.filterNot { item -> item.id == id } }
        scope.launch {
            clickTrackRepository.remove(id)
        }
    }

    override fun onItemRemoveUndo() {
        val removed = removedItem ?: return
        removedItem = null
        scope.launch {
            val restoredId = clickTrackRepository.insert(removed.clickTrack)
            val ordering = items.value.map { it.id }.filter { it != restoredId }.toMutableList()
            ordering.add(removed.index.coerceAtMost(ordering.size), restoredId)
            clickTrackRepository.updateOrdering(ordering)
        }
    }

    override fun onMenuClick() = drawerNavigation.openDrawer()

    override fun onItemMove(from: Int, to: Int) {
        items.update { it.move(from, to) }
    }

    override fun onItemMoveFinished() {
        clickTrackRepository.updateOrdering(items.value.map(ClickTrackWithDatabaseId::id))
    }

    override fun onMetronomeClick() = navigation.pushIfUnique(ScreenConfiguration.Metronome)

    override fun onMetronomeTogglePlay() {
        if (state.value.metronome?.isPlaying == true) {
            playerServiceAccess.stop()
        } else {
            playerServiceAccess.start(ClickTrackId.Builtin.Metronome)
        }
    }

    override fun onMetronomeBpmChange(bpmDiff: BeatsPerMinuteOffset) {
        userPreferences.metronomeBpm.edit { it + bpmDiff }
    }

    override fun onMetronomeExpandedChange(isExpanded: Boolean) {
        userPreferences.metronomeShortcut.value = if (isExpanded) MetronomeShortcutMode.EXPANDED else MetronomeShortcutMode.COLLAPSED
    }

    override fun onMetronomeHide() {
        val current = userPreferences.metronomeShortcut.value
        if (current == MetronomeShortcutMode.HIDDEN) return
        modeBeforeHiding = current
        userPreferences.metronomeShortcut.value = MetronomeShortcutMode.HIDDEN
    }

    override fun onMetronomeHideUndo() {
        userPreferences.metronomeShortcut.value = modeBeforeHiding
    }

    override fun onMetronomeShow() {
        userPreferences.metronomeShortcut.value = MetronomeShortcutMode.EXPANDED
    }

    override fun onNowPlayingClick() {
        when (val id = state.value.playback?.id) {
            is ClickTrackId.Database -> navigation.pushIfUnique(ScreenConfiguration.PlayClickTrack(id = id))
            ClickTrackId.Builtin.Metronome -> navigation.pushIfUnique(ScreenConfiguration.Metronome)
            else -> Unit
        }
    }

    override fun onNowPlayingTogglePause() {
        val playback = state.value.playback ?: return
        if (playback.progress.isPaused) playerServiceAccess.resume() else playerServiceAccess.pause()
    }

    override fun onNowPlayingStop() = playerServiceAccess.stop()

    private fun defaultNewClickTrack(suggestedNewClickTrackName: String) = ClickTrack(
        name = suggestedNewClickTrackName,
        cues = listOf(DefaultCue),
        loop = true,
    )

    private class RemovedItem(val clickTrack: ClickTrack, val index: Int)
}
