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
    bpm = artwork.bpm.value,
    trackName = title.takeIf { track != null && it != track.cueName }?.take(MAX_TEXT_LENGTH),
    title = (track?.cueName ?: title).take(MAX_TEXT_LENGTH),
    caption = artwork.caption,
    isPaused = isPaused,
    buttons = if (track != null) cueButtons(isPaused) else tempoButtons(isPaused),
    staleToggleLabel = getString(MultiplatformRes.string.general_play_pause),
    tempoStep = PLAYING_NOW_TEMPO_STEP,
    url = AppLink.Playable(id).toUrl(),
    track = track?.let { track ->
        PlaybackActivityState.Track(
            strip = artwork.strip?.segments.orEmpty()
                .takeIf { it.size <= MAX_STRIP_SEGMENTS }
                .orEmpty()
                .flatMap { listOf(it.start, it.end, it.averageFillLevel) }
                .map { (it * STRIP_SCALE).roundToInt() },
            cueIndex = track.cueIndex,
            nextLabel = track.nextLabel.take(MAX_TEXT_LENGTH),
            cueDurationSeconds = track.cueDuration.toDouble(DurationUnit.SECONDS),
            cueRemainingSeconds = track.cueRemaining?.toDouble(DurationUnit.SECONDS),
        )
    },
)

private const val MAX_TEXT_LENGTH = 100
private const val STRIP_SCALE = 1000
private const val MAX_STRIP_SEGMENTS = 150
