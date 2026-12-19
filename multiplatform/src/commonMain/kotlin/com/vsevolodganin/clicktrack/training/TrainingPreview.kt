package com.vsevolodganin.clicktrack.training

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.asTimeGiven
import kotlin.time.Duration

data class TrainingPreview(val steps: List<Step>) {
    data class Step(val bpm: Int, val duration: Duration)

    val totalDuration: Duration = steps.fold(Duration.ZERO) { acc, step -> acc + step.duration }
}

fun ClickTrack.toTrainingPreview(): TrainingPreview = TrainingPreview(
    steps = cues.map { cue ->
        TrainingPreview.Step(
            bpm = cue.bpm.value,
            duration = cue.duration.asTimeGiven(cue.bpm, cue.timeSignature),
        )
    },
)
