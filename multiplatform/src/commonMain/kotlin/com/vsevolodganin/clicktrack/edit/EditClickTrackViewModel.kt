package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import kotlinx.coroutines.flow.StateFlow

interface EditClickTrackViewModel {
    val state: StateFlow<EditClickTrackState?>
    val canUndo: StateFlow<Boolean>
    val canUndoInCueSheet: StateFlow<Boolean>
    val removedCues: StateFlow<RemovedCues?>
    val selectionIds: StateFlow<Set<String>>
    val stackLeadId: StateFlow<String?>
    val isLeaveConfirmationShown: StateFlow<Boolean>

    fun onBackClick()

    fun onDoneClick()

    fun onLeaveSave()

    fun onLeaveDiscard()

    fun onLeaveCancel()

    fun onUndoClick()

    fun onCueSheetOpened()

    fun onCueSheetUndoClick()

    fun onRemovedMessageDismiss()

    fun onNameChange(name: String)

    fun onTempoOffsetChange(offset: BeatsPerMinuteOffset)

    fun onLoopChange(isLooped: Boolean)

    fun onSectionChange(section: CueSection)

    fun onAddCueClick()

    fun onCueSelect(id: String)

    fun onCueRemove(id: String)

    fun onCueSelectionToggle(id: String)

    fun onSelectionToggleAll()

    fun onSelectionClose()

    fun onSelectionRemove()

    fun onCueDuplicate(id: String)

    fun onCueNameChange(id: String, name: String)

    fun onCueBpmChange(id: String, bpm: BeatsPerMinute)

    fun onCueEndBpmChange(id: String, endBpm: BeatsPerMinute)

    fun onCueGradualTempoToggle(id: String)

    fun onCueTimeSignatureChange(id: String, timeSignature: TimeSignature)

    fun onCueDurationChange(id: String, duration: CueDuration)

    fun onCueDurationTypeChange(id: String, durationType: CueDuration.Type)

    fun onCuePatternChange(id: String, pattern: NotePattern)

    fun onCueVampChange(id: String, isVamp: Boolean)

    fun onItemMoveStarted(id: String)

    fun onItemMove(from: Int, to: Int)

    fun onItemMoveFinished()
}

data class RemovedCues(val firstName: String?, val firstIndex: Int, val count: Int)
