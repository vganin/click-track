package com.vsevolodganin.clicktrack.ui.preview

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm

val PREVIEW_CLICK_TRACK_1 = ClickTrackWithDatabaseId(
    id = ClickTrackId.Database(1),
    value = ClickTrack(
        name = "Preview 1",
        cues = listOf(
            Cue(
                bpm = 60.bpm,
                timeSignature = TimeSignature(3, 4),
                duration = CueDuration.Beats(4),
            ),
            Cue(
                bpm = 150.bpm,
                timeSignature = TimeSignature(3, 4),
                duration = CueDuration.Beats(4),
            ),
            Cue(
                bpm = 200.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Beats(4),
            ),
            Cue(
                bpm = 100.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Beats(4),
            ),
        ),
        loop = false,
    ),
)

val PREVIEW_CLICK_TRACK_2 = ClickTrackWithDatabaseId(
    id = ClickTrackId.Database(2),
    value = ClickTrack(
        name = "Preview 2",
        cues = listOf(
            Cue(
                bpm = 100.bpm,
                timeSignature = TimeSignature(3, 4),
                duration = CueDuration.Beats(2),
            ),
            Cue(
                bpm = 120.bpm,
                timeSignature = TimeSignature(2, 4),
                duration = CueDuration.Beats(4),
            ),
            Cue(
                bpm = 300.bpm,
                timeSignature = TimeSignature(5, 4),
                duration = CueDuration.Beats(6),
            ),
        ),
        loop = false,
    ),
)

val PREVIEW_GRADUAL_TEMPO_CLICK_TRACK = ClickTrackWithDatabaseId(
    id = ClickTrackId.Database(3),
    value = ClickTrack(
        name = "Preview 3",
        cues = listOf(
            Cue(
                bpm = 80.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Measures(1),
            ),
            Cue(
                bpm = 80.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Measures(4),
                endBpm = 140.bpm,
            ),
            Cue(
                bpm = 140.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Measures(2),
                endBpm = 60.bpm,
            ),
        ),
        loop = false,
    ),
)
