package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.ui.piece.CueStripSegment

data class PlayerArtwork(val tempo: TempoArtwork, val shape: TempoArtwork.Strip)

suspend fun clickTrackPlayerArtwork(clickTrack: ClickTrack, cueIndex: Int): PlayerArtwork {
    val tempo = clickTrack.cueArtwork(cueIndex)
    return PlayerArtwork(tempo, tempo.strip ?: TempoArtwork.Strip(emptyList(), cueIndex))
}

suspend fun metronomePlayerArtwork(metronome: ClickTrack): PlayerArtwork {
    val cue = metronome.cues.single()
    val beatCount = cue.timeSignature.noteCount
    val segments = cue.accents.orEmpty().fittedTo(beatCount).mapIndexed { index, accent ->
        CueStripSegment(
            start = index.toFloat() / beatCount,
            end = (index + 1).toFloat() / beatCount,
            fillLevel = when (accent) {
                BeatAccent.STRONG -> STRONG_LEVEL
                BeatAccent.WEAK -> WEAK_LEVEL
                BeatAccent.MUTED -> 0f
            },
        )
    }
    return PlayerArtwork(metronomeArtwork(metronome), TempoArtwork.Strip(segments, cueIndex = 0))
}

suspend fun polyrhythmPlayerArtwork(polyrhythm: TwoLayerPolyrhythm): PlayerArtwork {
    val cycle = polyrhythm.layer1 * polyrhythm.layer2
    val hits = (0 until cycle).filter { it % polyrhythm.layer1 == 0 || it % polyrhythm.layer2 == 0 }
    val segments = hits.mapIndexed { index, hit ->
        CueStripSegment(
            start = hit.toFloat() / cycle,
            end = (hits.getOrNull(index + 1) ?: cycle).toFloat() / cycle,
            fillLevel = if (hit == 0) STRONG_LEVEL else WEAK_LEVEL,
        )
    }
    return PlayerArtwork(polyrhythmArtwork(polyrhythm), TempoArtwork.Strip(segments, cueIndex = 0))
}

private const val STRONG_LEVEL = 1f
private const val WEAK_LEVEL = 0.45f
