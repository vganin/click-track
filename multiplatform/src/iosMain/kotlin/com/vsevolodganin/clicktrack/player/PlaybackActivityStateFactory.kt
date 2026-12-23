package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.general_play_pause
import com.vsevolodganin.clicktrack.link.AppLink
import com.vsevolodganin.clicktrack.link.toUrl
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import org.jetbrains.compose.resources.getString

suspend fun NowPlayingContent.toActivityState() = PlaybackActivityState(
    bpm = artwork.bpm.value.takeIf { track == null },
    title = title,
    caption = track?.summary ?: artwork.caption,
    toggleLabel = getString(MultiplatformRes.string.general_play_pause),
    url = AppLink.Playable(id).toUrl(),
    strip = artwork.strip?.segments.orEmpty()
        .takeIf { it.size <= MAX_STRIP_SEGMENTS }
        .orEmpty()
        .flatMap { listOf(it.start, it.end, it.fillLevel) }
        .map { (it * STRIP_SCALE).roundToInt() },
    remainingSeconds = track?.takeUnless { isPaused || it.isLooping }?.let { (it.duration - it.position).toDouble(DurationUnit.SECONDS) },
)

private const val STRIP_SCALE = 1000
private const val MAX_STRIP_SEGMENTS = 150
