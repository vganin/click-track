package com.vsevolodganin.clicktrack.calibration

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm

val CALIBRATION_BPM: BeatsPerMinute = 90.bpm

fun calibrationClickTrack(name: String) = ClickTrack(
    name = name,
    cues = listOf(
        Cue(
            bpm = CALIBRATION_BPM,
            pattern = NotePattern.STRAIGHT_X1,
            timeSignature = TimeSignature(4, 4),
            duration = CueDuration.Beats(4),
        ),
    ),
    loop = true,
)
