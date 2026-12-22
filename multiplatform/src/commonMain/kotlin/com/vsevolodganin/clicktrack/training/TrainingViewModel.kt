package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import kotlin.time.Duration
import kotlinx.coroutines.flow.StateFlow

interface TrainingViewModel {
    val state: StateFlow<TrainingState>

    fun onBackClick()

    fun onCreateClick()

    fun onReset()

    fun onStartingTempoChange(tempo: BeatsPerMinute)

    fun onTempoChangeSet(tempoChange: BeatsPerMinute)

    fun onModeChange(mode: TrainingMode)

    fun onSegmentLengthChange(segmentLength: CueDuration)

    fun onSegmentLengthTypeChange(type: CueDuration.Type)

    fun onEndingKindChange(kind: TrainingEndingKind)

    fun onEndingTempoChange(tempo: BeatsPerMinute)

    fun onEndingTimeChange(time: Duration)
}
