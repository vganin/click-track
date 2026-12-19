package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.TimeSignature
import kotlin.time.Duration.Companion.minutes

val DefaultEndingByTempo = TrainingEditState.Ending.ByTempo(160)
val DefaultEndingByTime = TrainingEditState.Ending.ByTime(4.minutes)
val DefaultTrainingTimeSignature = TimeSignature(4, 4)
