package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.ui.piece.CueStripSegment
import kotlin.time.Duration

data class NowPlayingContent(
    val id: PlayableId,
    val title: String,
    val subtitle: String,
    val isPaused: Boolean,
    val artwork: TempoArtwork,
    val track: Track?,
) {
    data class Track(
        val duration: Duration,
        val position: Duration,
        val cueIndex: Int,
        val hasNextCue: Boolean,
        val cueName: String,
        val nextLabel: String,
        val cueDuration: Duration,
        val cueRemaining: Duration,
    )
}

data class TempoArtwork(
    val bpm: BeatsPerMinute,
    val caption: String,
    val strip: Strip?,
) {
    data class Strip(val segments: List<CueStripSegment>, val cueIndex: Int)
}
