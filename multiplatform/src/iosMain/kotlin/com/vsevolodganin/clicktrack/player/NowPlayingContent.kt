package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.PlayableId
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
        val cueRemaining: Duration?,
    )
}
