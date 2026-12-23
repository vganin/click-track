package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.cueAt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest

@OptIn(ExperimentalCoroutinesApi::class)
fun ClickTrack.currentCueIndex(progress: Flow<PlayProgress?>): Flow<Int> = progress.transformLatest { currentProgress ->
    if (currentProgress == null) {
        emit(0)
        return@transformLatest
    }
    while (true) {
        val cue = cueAt(currentProgress.realPosition) ?: break
        emit(cue.index)
        if (currentProgress.isPaused || cue.index == cues.lastIndex) break
        delay((cue.duration - cue.elapsed).coerceAtLeast(MIN_CHECK_INTERVAL))
    }
}.distinctUntilChanged()

private val MIN_CHECK_INTERVAL = 10.milliseconds
