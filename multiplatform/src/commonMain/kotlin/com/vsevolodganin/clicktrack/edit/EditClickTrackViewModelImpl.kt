package com.vsevolodganin.clicktrack.edit

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.convertedTo
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.collection.immutable.move
import com.vsevolodganin.clicktrack.utils.collection.immutable.remove
import com.vsevolodganin.clicktrack.utils.collection.immutable.replace
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

@AssistedInject
class EditClickTrackViewModelImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val config: ScreenConfiguration.EditClickTrack,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
) : EditClickTrackViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            config: ScreenConfiguration.EditClickTrack,
        ): EditClickTrackViewModelImpl
    }

    private val history = instanceKeeper.getOrCreate(key = "history") { EditHistory() }
    private val _state: MutableStateFlow<EditClickTrackState?> = MutableStateFlow(consumeSavedState())
    private val _removedCue: MutableStateFlow<RemovedCue?> = MutableStateFlow(null)

    override val state: StateFlow<EditClickTrackState?> = _state
    override val canUndo: StateFlow<Boolean> = history.canUndo
    override val removedCue: StateFlow<RemovedCue?> = _removedCue

    init {
        registerSaveStateFor(state)

        if (_state.value == null) {
            coroutineScope().launch {
                _state.value = clickTrackRepository.getById(config.id).firstOrNull()?.value?.toEditState()
            }
        }
    }

    override fun onBackClick() = navigation.pop()

    override fun onDoneClick() {
        val playScreen = ScreenConfiguration.PlayClickTrack(config.id)
        navigation.navigate { stack ->
            val previousScreens = stack.dropLast(1)
            if (previousScreens.lastOrNull() == playScreen) previousScreens else previousScreens + playScreen
        }
    }

    override fun onUndoClick() {
        val current = _state.value ?: return
        val previous = history.undo() ?: return
        val isSelectedCueKept = previous.cues.any { it.id == current.selectedCueId }
        update(
            previous.copy(
                selectedCueId = if (isSelectedCueKept) {
                    current.selectedCueId
                } else {
                    previous.cues.getOrNull(current.selectedCueIndex.coerceAtMost(previous.cues.lastIndex))?.id
                },
            ),
        )
    }

    override fun onRemovedMessageDismiss() {
        _removedCue.value = null
    }

    override fun onNameChange(name: String) = edit(EditChange.Name) {
        copy(name = name)
    }

    override fun onToggleLoop() = edit(EditChange.Single) {
        copy(loop = !loop)
    }

    override fun onTempoOffsetChange(offset: BeatsPerMinuteOffset) = edit(EditChange.TempoOffset) {
        copy(tempoOffset = offset)
    }

    override fun onAddCueClick() = edit(EditChange.Single) {
        val newCue = EditCueState(cue = cues.lastOrNull()?.cue?.copy(name = null) ?: DefaultCue)
        copy(cues = cues + newCue, selectedCueId = newCue.id)
    }

    override fun onCueSelect(id: String) {
        _state.value = _state.value?.copy(selectedCueId = id)
    }

    override fun onCueRemove(id: String) {
        val current = _state.value ?: return
        val index = current.cues.indexOfFirst { it.id == id }
        if (index < 0 || current.cues.size == 1) return
        edit(EditChange.Single) {
            val remainingCues = cues.remove(index)
            copy(
                cues = remainingCues,
                selectedCueId = if (selectedCue?.id == id) remainingCues[(index - 1).coerceAtLeast(0)].id else selectedCueId,
            )
        }
        _removedCue.value = RemovedCue(name = current.cues[index].cue.name, index = index)
    }

    override fun onCueDuplicate(id: String) = edit(EditChange.Single) {
        val index = cues.indexOfFirst { it.id == id }
        if (index < 0) return@edit this
        val duplicate = EditCueState(cue = cues[index].cue)
        copy(cues = cues.toMutableList().apply { add(index + 1, duplicate) }, selectedCueId = duplicate.id)
    }

    override fun onCueNameChange(id: String, name: String) = editCue(id, EditChange.CueName(id)) {
        copy(name = name)
    }

    override fun onCueBpmChange(id: String, bpm: BeatsPerMinute) = editCue(id, EditChange.CueBpm(id)) {
        copy(bpm = bpm)
    }

    override fun onCueTimeSignatureChange(id: String, timeSignature: TimeSignature) = editCue(id, EditChange.Single) {
        copy(timeSignature = timeSignature)
    }

    override fun onCueDurationChange(id: String, duration: CueDuration) = editCue(id, EditChange.CueLength(id)) {
        copy(duration = duration)
    }

    override fun onCueDurationTypeChange(id: String, durationType: CueDuration.Type) {
        val tempoOffset = _state.value?.tempoOffset ?: return
        editCue(id, EditChange.Single) {
            copy(duration = duration.convertedTo(durationType, tempo = bpm + tempoOffset, timeSignature = timeSignature))
        }
    }

    override fun onCuePatternChange(id: String, pattern: NotePattern) = editCue(id, EditChange.Single) {
        copy(pattern = pattern)
    }

    override fun onItemMove(from: Int, to: Int) = edit(EditChange.Move) {
        copy(cues = cues.move(from, to))
    }

    override fun onItemMoveFinished() = history.finishMove()

    private fun editCue(id: String, change: EditChange, transform: Cue.() -> Cue) = edit(change) {
        copy(cues = cues.replace(cues.indexOfFirst { it.id == id }) { it.copy(cue = it.cue.transform()) })
    }

    private fun edit(change: EditChange, transform: EditClickTrackState.() -> EditClickTrackState) {
        val current = _state.value ?: return
        val new = current.transform()
        if (new == current) return
        history.record(current, change)
        update(new)
    }

    private fun update(newState: EditClickTrackState) {
        _state.value = newState
        _removedCue.value = null
        clickTrackRepository.update(config.id, newState.toClickTrack())
    }
}
