package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class PlayClickTrackState(
    val clickTrack: ClickTrackWithDatabaseId,
    val playProgress: PlayProgress?,
    val pendingSeek: Duration? = null,
)

val PlayClickTrackState.isSounding: Boolean get() = playProgress?.isPaused == false
