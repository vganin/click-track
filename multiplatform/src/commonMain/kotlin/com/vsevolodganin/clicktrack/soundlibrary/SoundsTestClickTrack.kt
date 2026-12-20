package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature

fun soundTestClickTrack(
    bpm: BeatsPerMinute,
    timeSignature: TimeSignature,
    loop: Boolean,
) = ClickTrack(
    name = "",
    cues = listOf(
        Cue(
            bpm = bpm,
            pattern = NotePattern.STRAIGHT_X1,
            timeSignature = timeSignature,
            duration = CueDuration.Beats(timeSignature.noteCount.coerceAtLeast(1)),
        ),
    ),
    loop = loop,
)
