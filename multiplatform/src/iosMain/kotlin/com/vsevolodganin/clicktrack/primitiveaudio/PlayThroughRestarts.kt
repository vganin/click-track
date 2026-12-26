package com.vsevolodganin.clicktrack.primitiveaudio

import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.player.startingAt
import com.vsevolodganin.clicktrack.utils.time.rem
import kotlin.time.Duration
import kotlin.time.TimeSource
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select

internal suspend fun playThroughRestarts(
    startingAt: Duration,
    segments: Sequence<PlaybackSegment>,
    playerEvents: Sequence<PlayerEvent>,
    restarts: ReceiveChannel<Unit>,
    timeSource: TimeSource,
    play: suspend (startingAt: Duration, segments: Sequence<PlaybackSegment>, playerEvents: Sequence<PlayerEvent>) -> Unit,
) {
    var elapsed = Duration.ZERO
    while (true) {
        val startedAt = timeSource.markNow()
        val (position, segmentsLeft) = segments.after(startingAt, elapsed)
        val isFinished = coroutineScope {
            val playback = async {
                play(
                    position,
                    segmentsLeft,
                    if (elapsed == Duration.ZERO) playerEvents else playerEvents.startingAt(elapsed),
                )
            }
            select {
                playback.onAwait { true }
                restarts.onReceive {
                    elapsed += startedAt.elapsedNow()
                    playback.cancelAndJoin()
                    false
                }
            }
        }
        if (isFinished) return
    }
}
