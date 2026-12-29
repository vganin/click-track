package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.playedRange
import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class PlayClickTrackState(
    val clickTrack: ClickTrackWithDatabaseId,
    val playProgress: PlayProgress?,
    val pendingSeek: Duration? = null,
    val heldCueIndex: Int? = null,
)

val PlayClickTrackState.isSounding: Boolean get() = playProgress?.isPaused == false

val PlayClickTrackState.idlePosition: Duration get() = clickTrack.value.playedRange.start
