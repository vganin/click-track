package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.player.PlayerEvent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

data class BeatTick(val at: Duration, val isStrong: Boolean)

fun Sequence<PlayerEvent>.beatTicks(startsAt: Duration = Duration.ZERO): Sequence<BeatTick> = sequence {
    var time = startsAt
    for (event in this@beatTicks) {
        val soundType = event.soundType
        if (soundType != null) {
            yield(BeatTick(at = time, isStrong = soundType == ClickSoundType.STRONG))
        }
        time += event.duration
    }
}

fun Sequence<BeatTick>.upcoming(position: Duration): Sequence<BeatTick> = dropWhile { it.at < position - BEAT_TICK_TOLERANCE }

private val BEAT_TICK_TOLERANCE = 10.milliseconds
