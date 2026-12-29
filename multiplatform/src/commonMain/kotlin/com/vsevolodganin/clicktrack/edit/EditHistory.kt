package com.vsevolodganin.clicktrack.edit

import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import kotlin.time.ComparableTimeMark
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class EditHistory(private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic) : InstanceKeeper.Instance {
    private data class LastChange(val key: Any, val time: ComparableTimeMark)

    private val previousStates = ArrayDeque<EditClickTrackState>()
    private var lastChange: LastChange? = null
    private var checkpoint = 0

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo

    private val _canUndoToCheckpoint = MutableStateFlow(false)
    val canUndoToCheckpoint: StateFlow<Boolean> = _canUndoToCheckpoint

    fun record(previousState: EditClickTrackState, change: EditChange) {
        val now = timeSource.markNow()
        val isContinued = lastChange?.let { it.key == change && (change is EditChange.Move || now - it.time < MERGE_WINDOW) } == true
        lastChange = LastChange(change, now).takeIf { change !is EditChange.Single }
        if (isContinued) return

        previousStates.addLast(previousState)
        if (previousStates.size > MAX_SIZE) {
            previousStates.removeFirst()
            checkpoint = (checkpoint - 1).coerceAtLeast(0)
        }
        updateAvailability()
    }

    fun finishMove() {
        if (lastChange?.key is EditChange.Move) lastChange = null
    }

    fun undo(): EditClickTrackState? {
        lastChange = null
        return previousStates.removeLastOrNull().also { updateAvailability() }
    }

    fun setCheckpoint() {
        lastChange = null
        checkpoint = previousStates.size
        updateAvailability()
    }

    private fun updateAvailability() {
        _canUndo.value = previousStates.isNotEmpty()
        _canUndoToCheckpoint.value = previousStates.size > checkpoint
    }

    private companion object {
        val MERGE_WINDOW = 600.milliseconds
        const val MAX_SIZE = 100
    }
}

sealed interface EditChange {
    data object Single : EditChange

    data object Move : EditChange

    data object Name : EditChange

    data object TempoOffset : EditChange

    data class CueName(val id: String) : EditChange

    data class CueBpm(val id: String) : EditChange

    data class CueEndBpm(val id: String) : EditChange

    data class CueLength(val id: String) : EditChange
}
