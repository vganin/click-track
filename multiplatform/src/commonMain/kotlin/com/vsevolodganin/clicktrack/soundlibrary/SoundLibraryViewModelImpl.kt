package com.vsevolodganin.clicktrack.soundlibrary

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.doOnPause
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.UserClickSounds
import com.vsevolodganin.clicktrack.player.PlaybackState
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val soundWaveforms: SoundWaveforms,
) : SoundLibraryViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): SoundLibraryViewModelImpl
    }

    private val scope = coroutineScope()

    private val savedState: SoundLibraryState? = consumeSavedState()
    private val editor = MutableStateFlow(savedState?.editor)
    private val removedItem = MutableStateFlow(savedState?.removedItem)
    private val waveforms = MutableStateFlow<Map<String, List<Float>>>(emptyMap())
    private val requestedWaveforms = mutableSetOf<String>()

    private val userSounds = clickSoundsRepository.getAll()
        .onEach(::requestWaveforms)

    private val library = combine(
        userPreferences.selectedSoundsId.flow,
        userSounds,
        playerServiceAccess.playbackState(),
        waveforms,
    ) { selectedId, userItems, playbackState, waveforms ->
        val previewedId = playbackState.previewedSoundsId()
        LibraryContent(
            builtinItems = BuiltinClickSounds.entries.map { it.toItem(selectedId, previewedId) },
            userItems = userItems.map { it.toItem(selectedId, previewedId, waveforms) },
            playbackState = playbackState?.takeIf { previewedId != null },
        )
    }

    override val state: StateFlow<SoundLibraryState?> = combine(
        library,
        userPreferences.metronomeBpm.flow,
        userPreferences.metronomeTimeSignature.flow,
        editor,
        removedItem,
    ) { library, bpm, timeSignature, editor, removedItem ->
        SoundLibraryState(
            builtinItems = library.builtinItems,
            userItems = library.userItems,
            previewBpm = bpm,
            previewTimeSignature = timeSignature,
            previewProgress = library.playbackState?.progress,
            editor = editor?.takeIf { editor -> library.userItems.any { it.id == editor.id } },
            removedItem = removedItem,
        )
    }.stateIn(scope, SharingStarted.Eagerly, savedState)

    init {
        registerSaveStateFor(state)

        lifecycle.doOnPause {
            val state = state.value ?: return@doOnPause
            if (state.builtinItems.any { it.isPlaying } || state.userItems.any { it.isPlaying }) {
                playerServiceAccess.stop()
            }
        }
    }

    override fun onBackClick() = navigation.pop()

    override fun onAddNewClick() {
        scope.launch {
            val id = clickSoundsRepository.insert(ClickSounds(null, null))
            editor.value = SoundEditorState(id = id, isNew = true)
            soundChooser.launchFor(id, ClickSoundType.STRONG)
        }
    }

    override fun onItemClick(id: ClickSoundsId) {
        userPreferences.selectedSoundsId.value = id
        if (canPreview(id) && !isPlaying(id)) {
            startPreview(id, loop = false)
        }
    }

    override fun onItemPreviewToggle(id: ClickSoundsId) {
        when {
            isPlaying(id) -> playerServiceAccess.stop()
            canPreview(id) -> startPreview(id, loop = true)
        }
    }

    override fun onItemEdit(id: ClickSoundsId.Database) {
        editor.value = SoundEditorState(id = id, isNew = false)
    }

    override fun onItemRemove(id: ClickSoundsId.Database) {
        scope.launch {
            val removed = clickSoundsRepository.getByIdNow(id) ?: return@launch
            val removedName = state.value?.userItems?.firstOrNull { it.id == id }?.let { item -> item.name.ifBlank { item.fallbackName } }
            if (isPlaying(id)) {
                playerServiceAccess.stop()
            }
            val wasSelected = userPreferences.selectedSoundsId.value == id
            if (wasSelected) {
                userPreferences.selectedSoundsId.value = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP)
            }
            editor.update { it?.takeIf { editor -> editor.id != id } }
            clickSoundsRepository.remove(id)
            removedItem.value = RemovedSounds(sounds = removed, name = removedName, wasSelected = wasSelected)
        }
    }

    override fun onUndoRemove() {
        val removed = removedItem.value ?: return
        removedItem.value = null
        scope.launch {
            clickSoundsRepository.restore(removed.sounds)
            if (removed.wasSelected) {
                userPreferences.selectedSoundsId.value = removed.sounds.id
            }
        }
    }

    override fun onRemovedMessageDismiss() {
        removedItem.value = null
    }

    override fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType) {
        scope.launch {
            soundChooser.launchFor(id, type)
        }
    }

    override fun onEditorDismiss() {
        val closed = editor.value ?: return
        editor.value = null
        if (!closed.isNew) return
        scope.launch {
            val sounds = clickSoundsRepository.getByIdNow(closed.id)?.value ?: return@launch
            if (sounds.strongBeat == null && sounds.weakBeat == null) {
                clickSoundsRepository.remove(closed.id)
            } else {
                userPreferences.selectedSoundsId.value = closed.id
            }
        }
    }

    override fun onNameChange(id: ClickSoundsId.Database, name: String) {
        updateSounds(id) { it.copy(name = name.takeIf(String::isNotBlank)) }
    }

    override fun onSameSoundForWeakBeatChange(id: ClickSoundsId.Database, isSame: Boolean) {
        updateSounds(id) { sounds ->
            val strongBeat = sounds.strongBeat
            when {
                isSame && strongBeat != null -> sounds.copy(
                    weakBeat = strongBeat.copy(volume = ClickSoundSource.SAME_SOUND_WEAK_VOLUME, pitch = ClickSoundSource.DEFAULT_PITCH),
                )
                !isSame && sounds.isWeakBeatSameAsStrong -> sounds.copy(weakBeat = null)
                else -> sounds
            }
        }
    }

    override fun onVolumeChange(id: ClickSoundsId.Database, type: ClickSoundType, volume: Float) {
        updateSounds(id) { sounds ->
            val source = sounds.beatByType(type) ?: return@updateSounds sounds
            sounds.withBeat(type, source.copy(volume = volume.coerceIn(ClickSoundSource.VOLUME_RANGE)))
        }
    }

    override fun onPitchChange(id: ClickSoundsId.Database, type: ClickSoundType, pitch: Int) {
        updateSounds(id) { sounds ->
            val source = sounds.beatByType(type) ?: return@updateSounds sounds
            sounds.withBeat(type, source.copy(pitch = pitch.coerceIn(ClickSoundSource.PITCH_RANGE)))
        }
    }

    private fun updateSounds(id: ClickSoundsId.Database, transform: (ClickSounds) -> ClickSounds) {
        scope.launch {
            clickSoundsRepository.update(id, transform)
        }
    }

    private fun startPreview(id: ClickSoundsId, loop: Boolean) {
        playerServiceAccess.start(ClickTrackId.Builtin.ClickSoundsTest(id, loop = loop), soundsId = id)
    }

    private fun canPreview(id: ClickSoundsId): Boolean {
        return when (id) {
            is ClickSoundsId.Builtin -> true
            is ClickSoundsId.Database -> state.value?.userItems?.firstOrNull { it.id == id }?.canPreview == true
        }
    }

    private fun isPlaying(id: ClickSoundsId): Boolean {
        val state = state.value ?: return false
        return when (id) {
            is ClickSoundsId.Builtin -> state.builtinItems.any { it.id == id && it.isPlaying }
            is ClickSoundsId.Database -> state.userItems.any { it.id == id && it.isPlaying }
        }
    }

    private fun requestWaveforms(userItems: List<UserClickSounds>) {
        userItems
            .flatMap { it.value.asIterable }
            .map(ClickSoundSource::uri)
            .filter(requestedWaveforms::add)
            .forEach { uri ->
                scope.launch {
                    val peaks = soundWaveforms.get(uri)
                    waveforms.update { it + (uri to peaks) }
                }
            }
    }

    private fun PlaybackState?.previewedSoundsId(): ClickSoundsId? {
        return this?.id?.optionalCast<ClickTrackId.Builtin.ClickSoundsTest>()?.soundsId
    }

    private fun BuiltinClickSounds.toItem(selectedId: ClickSoundsId, previewedId: ClickSoundsId?): BuiltinSoundsItem {
        val id = ClickSoundsId.Builtin(this)
        return BuiltinSoundsItem(
            data = this,
            selected = id == selectedId,
            isPlaying = id == previewedId,
        )
    }

    private fun UserClickSounds.toItem(
        selectedId: ClickSoundsId,
        previewedId: ClickSoundsId?,
        waveforms: Map<String, List<Float>>,
    ): UserSoundsItem {
        val strongBeat = value.strongBeat.toSlot(waveforms)
        return UserSoundsItem(
            id = id,
            name = value.name.orEmpty(),
            fallbackName = strongBeat.fileName?.let(::nameFromFileName),
            strongBeat = strongBeat,
            weakBeat = value.weakBeat.toSlot(waveforms),
            isWeakBeatSameAsStrong = value.isWeakBeatSameAsStrong,
            selected = selectedId == id,
            isPlaying = previewedId == id,
        )
    }

    private fun ClickSoundSource?.toSlot(waveforms: Map<String, List<Float>>): SoundSlot {
        return SoundSlot(
            fileName = this?.let { documentMetadataHelper.getDisplayName(it.uri) ?: it.uri },
            hasError = this != null && (!documentMetadataHelper.hasReadPermission(uri) || !documentMetadataHelper.isAccessible(uri)),
            volume = this?.volume ?: ClickSoundSource.DEFAULT_VOLUME,
            pitch = this?.pitch ?: ClickSoundSource.DEFAULT_PITCH,
            waveform = this?.let { waveforms[it.uri] }.orEmpty(),
        )
    }

    private class LibraryContent(
        val builtinItems: List<BuiltinSoundsItem>,
        val userItems: List<UserSoundsItem>,
        val playbackState: PlaybackState?,
    )
}

fun nameFromFileName(fileName: String): String? {
    return fileName
        .substringAfterLast('/')
        .substringBeforeLast('.')
        .replace('_', ' ')
        .trim()
        .takeIf(String::isNotEmpty)
}
