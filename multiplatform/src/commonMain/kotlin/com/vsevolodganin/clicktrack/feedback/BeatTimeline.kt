package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.player.toPlayerEvents
import kotlin.math.floor
import kotlin.time.Duration

data class Beat(val at: Duration, val isStrong: Boolean)

class BeatTimeline(
    val duration: Duration,
    private val isLooped: Boolean,
    private val beats: List<Beat>,
) {
    fun beatsFrom(position: Duration): Sequence<Beat> = sequence {
        if (beats.isEmpty() || !duration.isPositive()) return@sequence
        val from = position.coerceAtLeast(Duration.ZERO)
        val firstIteration = if (isLooped) floor(from / duration).toInt() else 0
        val firstIndex = beats.binarySearchBy(from - duration * firstIteration) { it.at }.let { if (it >= 0) it else -it - 1 }
        for (index in firstIndex..beats.lastIndex) yield(beats[index].shifted(firstIteration))
        var iteration = firstIteration + 1
        while (isLooped) {
            for (beat in beats) yield(beat.shifted(iteration))
            iteration++
        }
    }

    private fun Beat.shifted(iteration: Int) = if (iteration == 0) this else copy(at = at + duration * iteration)
}

fun ClickTrack.beatTimeline(): BeatTimeline {
    var cueStart = Duration.ZERO
    val beats = buildList {
        for (cue in cues) {
            var elapsed = Duration.ZERO
            for (event in cue.toPlayerEvents(tempoOffset)) {
                if (event.soundType != null && event.isOnBeat) {
                    add(Beat(at = cueStart + elapsed, isStrong = event.soundType == ClickSoundType.STRONG))
                }
                elapsed += event.duration
            }
            cueStart += cue.durationAsTimeWithBpmOffset(tempoOffset)
        }
    }
    return BeatTimeline(duration = durationInTime, isLooped = loop, beats = beats)
}

fun TwoLayerPolyrhythm.beatTimeline(): BeatTimeline {
    var elapsed = Duration.ZERO
    val beats = buildList {
        for (event in toPlayerEvents()) {
            if (event.soundType != null) add(Beat(at = elapsed, isStrong = event.soundType == ClickSoundType.STRONG))
            elapsed += event.duration
        }
    }
    return BeatTimeline(duration = durationInTime, isLooped = true, beats = beats)
}
