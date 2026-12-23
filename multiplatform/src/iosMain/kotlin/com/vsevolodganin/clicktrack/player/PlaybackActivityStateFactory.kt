package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_play_pause
import com.vsevolodganin.clicktrack.link.AppLink
import com.vsevolodganin.clicktrack.link.toUrl
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import org.jetbrains.compose.resources.getString

suspend fun NowPlayingContent.toActivityState() = PlaybackActivityState(
    bpm = artwork.bpm.value,
    title = track?.cueName ?: title,
    caption = artwork.caption,
    isPaused = isPaused,
    toggleLabel = getString(if (isPaused) MultiplatformRes.string.general_play else MultiplatformRes.string.general_pause),
    staleToggleLabel = getString(MultiplatformRes.string.general_play_pause),
    url = AppLink.Playable(id).toUrl(),
    track = track?.let { track ->
        PlaybackActivityState.Track(
            strip = artwork.strip?.segments.orEmpty()
                .takeIf { it.size <= MAX_STRIP_SEGMENTS }
                .orEmpty()
                .flatMap { listOf(it.start, it.end, it.fillLevel) }
                .map { (it * STRIP_SCALE).roundToInt() },
            cueIndex = track.cueIndex,
            nextLabel = track.nextLabel,
            cueDurationSeconds = track.cueDuration.toDouble(DurationUnit.SECONDS),
            cueRemainingSeconds = track.cueRemaining.toDouble(DurationUnit.SECONDS),
        )
    },
)

private const val STRIP_SCALE = 1000
private const val MAX_STRIP_SEGMENTS = 150
