package com.vsevolodganin.clicktrack.premade

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration.Measures
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm

@Suppress("unused") // Used for scope
val PreMadeClickTracks.GriegMountainKing: ClickTrack
    get() = ClickTrack(
        name = "Grieg – In the Hall of the Mountain King",
        cues = listOf(
            Cue(
                name = "Theme",
                bpm = 138.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = Measures(33),
            ),
            Cue(
                name = "Stringendo",
                bpm = 138.bpm,
                endBpm = 176.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = Measures(16),
            ),
            Cue(
                name = "Più vivo",
                bpm = 176.bpm,
                endBpm = 220.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = Measures(24),
            ),
            Cue(
                name = "Coda",
                bpm = 220.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = Measures(15),
            ),
        ),
        loop = false,
    )
