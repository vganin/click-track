package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableId
import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class PlaybackState(
    val id: PlayableId,
    val progress: PlayProgress,
    val seekCount: Int = 0,
    val duration: Duration? = null,
    val section: CueSection? = null,
    val heldCueIndex: Int? = null,
    val continueCount: Int = 0,
) {
    fun progressIn(shownDuration: Duration): PlayProgress {
        if (duration == null || duration == shownDuration || !duration.isPositive() || !shownDuration.isPositive()) return progress
        return progress.stretched(shownDuration / duration)
    }
}
