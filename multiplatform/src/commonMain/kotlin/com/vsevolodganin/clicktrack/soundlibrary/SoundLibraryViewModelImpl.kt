package com.vsevolodganin.clicktrack.soundlibrary

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.doOnPause
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ItemSelection
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.model.UserClickSounds
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import com.vsevolodganin.clicktrack.utils.optionalCast
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@AssistedInject
class SoundLibraryViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val userPreferences: UserPreferencesRepository,
    private val clickSoundsRepository: ClickSoundsRepository,
    private val documentMetadataHelper: DocumentMetadataHelper,
    private val playerServiceAccess: PlayerServiceAccess,
    private val soundChooser: SoundChooser,
) : SoundLibraryViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): SoundLibraryViewModelImpl
    }

    private val scope = coroutineScope()

    override val state: StateFlow<SoundLibraryState?> = combine(
        userPreferences.selectedSoundsId.flow,
        clickSoundsRepository.getAll(),
        playerServiceAccess.playbackState().map { it?.id?.testedSoundsId() }.distinctUntilChanged(),
    ) { selectedId, userItems, playingId ->
        SoundLibraryState(
            buildList {
                this += BuiltinClickSounds.entries.map { it.toItem(selectedId, playingId) }
                this += userItems.map { it.toItem(selectedId, playingId) }
            },
        )
    }.stateIn(scope, SharingStarted.Eagerly, consumeSavedState())

    private val selection = ItemSelection(componentContext, ClickSoundsId.Database.serializer())
    override val selectionIds: StateFlow<Set<ClickSoundsId.Database>> = selection.selected

    private class Removal(val sounds: List<UserClickSounds>, val selectedId: ClickSoundsId?)

    private val lastRemoval = MutableStateFlow<Removal?>(null)
    override val removedIds: StateFlow<List<ClickSoundsId.Database>> = lastRemoval
        .map { removal -> removal?.sounds.orEmpty().map { it.id } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        registerSaveStateFor(state)

        scope.launch {
            state.filterNotNull().collect { selection.retain(it.userSoundsIds()) }
        }
    }

    private fun BuiltinClickSounds.toItem(selectedId: ClickSoundsId, playingId: ClickSoundsId?): SelectableClickSoundsItem.Builtin {
        val id = ClickSoundsId.Builtin(this)
        return SelectableClickSoundsItem.Builtin(
            data = this,
            isPlaying = id == playingId,
            selected = id == selectedId,
        )
    }

    private fun UserClickSounds.toItem(selectedId: ClickSoundsId, playingId: ClickSoundsId?): SelectableClickSoundsItem.UserDefined {
        return SelectableClickSoundsItem.UserDefined(
            id = id,
            strongBeat = value.strongBeat?.toFile(),
            weakBeat = value.weakBeat?.toFile(),
            isPlaying = id == playingId,
            selected = id == selectedId,
        )
    }

    init {
        lifecycle.doOnPause {
            val state = state.value ?: return@doOnPause
            if (state.items.any { it.isPlaying }) {
                playerServiceAccess.stop()
            }
        }
    }

    override fun onBackClick() = navigation.pop()

    override fun onAddNewClick() {
        lastRemoval.value = null
        scope.launch {
            clickSoundsRepository.insert(ClickSounds(null, null))
        }
    }

    override fun onItemClick(id: ClickSoundsId) {
        userPreferences.selectedSoundsId.value = id
    }

    override fun onItemRemove(id: ClickSoundsId.Database) = remove(setOf(id))

    override fun onItemSelectionToggle(id: ClickSoundsId.Database) = selection.toggle(id)

    override fun onSelectionToggleAll() = selection.toggleAll(state.value?.userSoundsIds().orEmpty())

    override fun onSelectionClose() = selection.clear()

    override fun onSelectionRemove() {
        remove(selection.selected.value)
        selection.clear()
    }

    override fun onUndoRemove() {
        val removal = lastRemoval.getAndUpdate { null } ?: return
        scope.launch {
            clickSoundsRepository.restore(removal.sounds)
            removal.selectedId?.let { selectedId ->
                userPreferences.selectedSoundsId.edit { if (it == FALLBACK_SOUNDS_ID) selectedId else it }
            }
        }
    }

    override fun onRemovedMessageDismiss() {
        lastRemoval.value = null
    }

    private fun remove(ids: Set<ClickSoundsId.Database>) {
        if (state.value?.items.orEmpty().any { it.isPlaying && it.id in ids }) playerServiceAccess.stop()
        scope.launch {
            val selectedId = userPreferences.selectedSoundsId.value.takeIf { it in ids }
            if (selectedId != null) userPreferences.selectedSoundsId.value = FALLBACK_SOUNDS_ID
            lastRemoval.value = Removal(sounds = clickSoundsRepository.remove(ids), selectedId = selectedId)
        }
    }

    private fun SoundLibraryState.userSoundsIds() = items.filterIsInstance<SelectableClickSoundsItem.UserDefined>().map { it.id }

    override fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType) {
        scope.launch {
            soundChooser.launchFor(id, type)
        }
    }

    override fun onItemSoundTestToggle(id: ClickSoundsId) {
        val testedItem = state.value?.items?.firstOrNull { it.id == id } ?: return

        if (testedItem.isPlaying) {
            playerServiceAccess.stop()
        } else {
            playerServiceAccess.start(ClickTrackId.Builtin.ClickSoundsTest(id), soundsId = id)
        }
    }

    private fun PlayableId.testedSoundsId(): ClickSoundsId? {
        return optionalCast<ClickTrackId.Builtin.ClickSoundsTest>()?.soundsId
    }

    private fun ClickSoundSource.toFile(): SoundFile {
        return SoundFile(
            name = documentMetadataHelper.getDisplayName(uri),
            hasError = !documentMetadataHelper.hasReadPermission(uri) || !documentMetadataHelper.isAccessible(uri),
        )
    }
}

private val FALLBACK_SOUNDS_ID = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP)
