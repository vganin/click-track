package com.vsevolodganin.clicktrack.edit

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_unnamed_click_track_template
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.navigate
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.backhandler.BackCallback
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ItemSelection
import com.vsevolodganin.clicktrack.common.NewClickTrackNameSuggester
import com.vsevolodganin.clicktrack.common.StringResolver
import com.vsevolodganin.clicktrack.common.copyName
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.collection.immutable.move
import com.vsevolodganin.clicktrack.utils.collection.immutable.replace
import com.vsevolodganin.clicktrack.utils.decompose.consumeSavedState
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.decompose.registerSaveStateFor
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.serializer

@AssistedInject
class EditClickTrackViewModelImpl(
    @Assisted componentContext: ComponentContext,
    @Assisted private val config: ScreenConfiguration.EditClickTrack,
    private val navigation: ScreenStackNavigation,
    private val clickTrackRepository: ClickTrackRepository,
    private val newClickTrackNameSuggester: NewClickTrackNameSuggester,
    private val stringResolver: StringResolver,
) : EditClickTrackViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
            config: ScreenConfiguration.EditClickTrack,
        ): EditClickTrackViewModelImpl
    }

    private val scope = coroutineScope()
    private val history = instanceKeeper.getOrCreate(key = "history") { EditHistory() }
    private val _state: MutableStateFlow<EditClickTrackState?> = MutableStateFlow(consumeSavedState())
    private val _removedCues: MutableStateFlow<RemovedCues?> = MutableStateFlow(null)
    private val _isLeaveConfirmationShown = MutableStateFlow(
        stateKeeper.consume(LEAVE_CONFIRMATION_KEY, Boolean.serializer()) ?: false,
    )
    private var savedClickTrack: ClickTrack? = stateKeeper.consume(SAVED_CLICK_TRACK_KEY, ClickTrack.serializer())
    private var isSaved = false
    private var move: Move? = null
    private val lengthConverter = CueLengthConverter()

    override val state: StateFlow<EditClickTrackState?> = _state
    override val canUndo: StateFlow<Boolean> = history.canUndo
    override val canUndoInCueSheet: StateFlow<Boolean> = history.canUndoToCheckpoint
    override val removedCues: StateFlow<RemovedCues?> = _removedCues
    override val isLeaveConfirmationShown: StateFlow<Boolean> = _isLeaveConfirmationShown

    init {
        registerSaveStateFor(state)
        stateKeeper.register(SAVED_CLICK_TRACK_KEY, ClickTrack.serializer()) { savedClickTrack }
        stateKeeper.register(LEAVE_CONFIRMATION_KEY, Boolean.serializer()) { _isLeaveConfirmationShown.value }
        backHandler.register(BackCallback(onBack = ::onBackClick))
    }

    private val selection = ItemSelection(componentContext, String.serializer())
    override val selectionIds: StateFlow<Set<String>> = selection.selected
    override val stackLeadId: StateFlow<String?> = selection.stackLead

    init {
        if (_state.value == null) {
            scope.launch {
                val clickTrack = if (config.id == null) newClickTrack() else clickTrackRepository.getById(config.id).firstOrNull()?.value
                val initialState = clickTrack?.toEditState() ?: return@launch
                savedClickTrack = initialState.toClickTrack()
                _state.value = initialState
            }
        }
    }

    override fun onBackClick() {
        if (hasUnsavedChanges()) {
            _isLeaveConfirmationShown.value = true
        } else {
            navigation.pop()
        }
    }

    override fun onLeaveSave() {
        _isLeaveConfirmationShown.value = false
        if (save() != null) navigation.pop()
    }

    override fun onLeaveDiscard() {
        _isLeaveConfirmationShown.value = false
        navigation.pop()
    }

    override fun onLeaveCancel() {
        _isLeaveConfirmationShown.value = false
    }

    override fun onDoneClick() {
        val playScreen = ScreenConfiguration.PlayClickTrack(save() ?: return)
        navigation.navigate { stack ->
            val previousScreens = stack.dropLast(1)
            if (previousScreens.lastOrNull() == playScreen) previousScreens else previousScreens + playScreen
        }
    }

    override fun onUndoClick() {
        val current = _state.value ?: return
        val previous = history.undo() ?: return
        val changedCue = previous.cues.firstOrNull { it !in current.cues }
        val isSelectedCueKept = previous.cues.any { it.id == current.selectedCueId }
        update(
            previous.copy(
                selectedCueId = when {
                    changedCue != null -> changedCue.id
                    isSelectedCueKept -> current.selectedCueId
                    else -> previous.cues.getOrNull(current.selectedCueIndex.coerceAtMost(previous.cues.lastIndex))?.id
                },
            ),
        )
    }

    override fun onCueSheetOpened() = history.setCheckpoint()

    override fun onCueSheetUndoClick() {
        if (canUndoInCueSheet.value) onUndoClick()
    }

    override fun onRemovedMessageDismiss() {
        _removedCues.value = null
    }

    override fun onNameChange(name: String) = edit(EditChange.Name) {
        copy(name = name)
    }

    override fun onTempoOffsetChange(offset: BeatsPerMinuteOffset) = edit(EditChange.TempoOffset) {
        copy(tempoOffset = offset)
    }

    override fun onLoopChange(isLooped: Boolean) = edit(EditChange.Single) {
        copy(loop = isLooped, section = null)
    }

    override fun onSectionChange(section: CueSection) = edit(EditChange.Single) {
        copy(section = section)
    }

    override fun onAddCueClick() = edit(EditChange.Single) {
        val newCue = EditCueState(cue = cues.lastOrNull()?.cue?.followingCue() ?: DefaultCue)
        copy(cues = cues + newCue, selectedCueId = newCue.id)
    }

    override fun onCueSelect(id: String) {
        _state.value = _state.value?.copy(selectedCueId = id)
    }

    override fun onCueRemove(id: String) = removeCues(setOf(id))

    override fun onCueSelectionToggle(id: String) = selection.toggle(id)

    override fun onSelectionToggleAll() = selection.toggleAll(_state.value?.cues.orEmpty().map { it.id })

    override fun onSelectionClose() = selection.clear()

    override fun onSelectionRemove() = removeCues(selection.selected.value)

    private fun removeCues(ids: Set<String>) {
        val current = _state.value ?: return
        val removedCues = current.cues.filter { it.id in ids }
        if (removedCues.isEmpty() || removedCues.size == current.cues.size) return
        edit(EditChange.Single) {
            val remainingCues = cues - removedCues.toSet()
            val previousCue = cues.take(selectedCueIndex).lastOrNull { it.id !in ids }
            withCues(remainingCues).copy(
                selectedCueId = if (selectedCue?.id in ids) (previousCue ?: remainingCues.first()).id else selectedCueId,
            )
        }
        val firstCue = removedCues.first()
        _removedCues.value = RemovedCues(
            firstName = firstCue.cue.name,
            firstIndex = current.cues.indexOf(firstCue),
            count = removedCues.size,
        )
    }

    override fun onCueDuplicate(id: String) {
        val cue = _state.value?.cues?.firstOrNull { it.id == id }?.cue ?: return
        scope.launch(Dispatchers.Main) {
            val copyName = cue.name?.takeIf(String::isNotBlank)?.let { stringResolver.copyName(it) }
            edit(EditChange.Single) {
                val index = cues.indexOfFirst { it.id == id }
                if (index < 0) return@edit this
                val duplicate = EditCueState(cue = cue.copy(name = copyName))
                withCues(cues.toMutableList().apply { add(index + 1, duplicate) }).copy(selectedCueId = duplicate.id)
            }
        }
    }

    override fun onCueNameChange(id: String, name: String) = editCue(id, EditChange.CueName(id)) {
        copy(name = name)
    }

    override fun onCueBpmChange(id: String, bpm: BeatsPerMinute) = editCue(id, EditChange.CueBpm(id)) {
        copy(bpm = bpm)
    }

    override fun onCueEndBpmChange(id: String, endBpm: BeatsPerMinute) = editCue(id, EditChange.CueEndBpm(id)) {
        copy(endBpm = endBpm)
    }

    override fun onCueGradualTempoToggle(id: String) = editCue(id, EditChange.Single) {
        copy(endBpm = if (endBpm == null) bpm + DEFAULT_TEMPO_CHANGE else null)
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
            copy(
                duration = lengthConverter.convert(
                    id,
                    duration,
                    durationType,
                    averageBeatIntervalWithBpmOffset(tempoOffset),
                    timeSignature,
                ),
            )
        }
    }

    override fun onCuePatternChange(id: String, pattern: NotePattern) = editCue(id, EditChange.Single) {
        copy(pattern = pattern)
    }

    override fun onCueVampChange(id: String, isVamp: Boolean) = editCue(id, EditChange.Single) {
        copy(isVamp = isVamp)
    }

    override fun onItemMoveStarted(id: String) {
        selection.startMove(id)
        val current = _state.value ?: return
        move = Move(before = current, ids = if (selection.stackLead.value != null) selection.selected.value else setOf(id))
    }

    override fun onItemMove(from: Int, to: Int) = edit(EditChange.Move) {
        val move = move ?: Move(before = this, ids = setOf(cues[from].id))
        withCues(selection.move(cues, from, to) { it.id }, move.ids, move.before)
    }

    override fun onItemMoveFinished() {
        if (selection.stackLead.value != null) onItemMove(0, 0)
        selection.finishMove()
        move = null
        history.finishMove()
    }

    private fun Cue.followingCue() = copy(name = null, bpm = finalBpm, endBpm = null, isVamp = false)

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
        _removedCues.value = null
        selection.retain(newState.cues.map { it.id })
    }

    private fun hasUnsavedChanges() = _state.value?.toClickTrack() != savedClickTrack

    private fun save(): ClickTrackId.Database? {
        val clickTrack = _state.value?.toClickTrack()
        if (isSaved || clickTrack == null) return null
        isSaved = true
        return config.id?.also { clickTrackRepository.update(it, clickTrack) } ?: clickTrackRepository.insert(clickTrack)
    }

    private suspend fun newClickTrack(): ClickTrack {
        val baseName = withContext(Dispatchers.Main) { stringResolver.resolve(Res.string.general_unnamed_click_track_template) }
        return ClickTrack(
            name = newClickTrackNameSuggester.suggest(baseName),
            cues = listOf(DefaultCue),
            loop = true,
        )
    }

    private class Move(val before: EditClickTrackState, val ids: Set<String>)

    private companion object {
        val DEFAULT_TEMPO_CHANGE = BeatsPerMinuteOffset(20)
        const val SAVED_CLICK_TRACK_KEY = "saved_click_track"
        const val LEAVE_CONFIRMATION_KEY = "leave_confirmation"
    }
}
