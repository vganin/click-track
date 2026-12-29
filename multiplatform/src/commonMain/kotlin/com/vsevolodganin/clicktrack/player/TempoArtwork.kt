package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.TEMPO_ARROW
import com.vsevolodganin.clicktrack.model.TempoCurve
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.ui.piece.CueStripSegment
import com.vsevolodganin.clicktrack.ui.piece.cueStripSegments
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import kotlin.math.min
import org.jetbrains.compose.resources.getString

data class TempoArtwork(
    val bpm: BeatsPerMinute,
    val caption: String,
    val strip: Strip?,
) {
    data class Strip(val segments: List<CueStripSegment>, val cueIndex: Int)
}

suspend fun ClickTrack.cueArtwork(cueIndex: Int): TempoArtwork {
    val cue = cues[cueIndex]
    return TempoArtwork(
        bpm = cue.bpm + tempoOffset,
        caption = artworkCaption(cue.timeSignature, cue.tempoCurve(tempoOffset)),
        strip = TempoArtwork.Strip(cueStripSegments(), cueIndex),
    )
}

suspend fun metronomeArtwork(metronome: ClickTrack): TempoArtwork {
    val cue = metronome.cues.single()
    return TempoArtwork(cue.bpm, artworkCaption(cue.timeSignature), strip = null)
}

suspend fun polyrhythmArtwork(polyrhythm: TwoLayerPolyrhythm): TempoArtwork {
    return TempoArtwork(polyrhythm.bpm, artworkCaption(timeSignature = null), strip = null)
}

private suspend fun artworkCaption(timeSignature: TimeSignature?, tempoCurve: TempoCurve? = null): String {
    val unit = getString(MultiplatformRes.string.metronome_bpm_label)
    val label = if (tempoCurve == null || tempoCurve.isConstant) unit else "$TEMPO_ARROW ${tempoCurve.end.value} $unit"
    return if (timeSignature != null) "$label, ${timeSignature.noteCount}/${timeSignature.noteValue}" else label
}

object TempoArtworkDesign {
    const val BACKGROUND_COLOR = 0xFF1B1A1A.toInt()
    const val TEMPO_COLOR = 0xFFEFEEEE.toInt()
    const val CAPTION_COLOR = 0xFFAFAEAE.toInt()
    const val CURRENT_CUE_COLOR = 0xFFC23B3B.toInt()
    const val OTHER_CUE_COLOR = 0x6B982D2D
    const val EMPTY_COLOR = 0x1FEFEEEE

    const val TEMPO_SIZE = 0.4
    const val CAPTION_SIZE = 0.09
    const val INSET = 0.09

    private const val STRIP_HEIGHT = 0.2
    private const val STRIP_GAP = 0.012
    private const val STRIP_CORNER_RADIUS = 0.018

    class StripBar(
        val left: Double,
        val top: Double,
        val width: Double,
        val height: Double,
        val fillStartTop: Double,
        val fillEndTop: Double,
        val cornerRadius: Double,
        val fillColor: Int,
    )

    fun stripBars(strip: TempoArtwork.Strip, side: Double): List<StripBar> {
        val inset = side * INSET
        val stripWidth = side - inset * 2
        val height = side * STRIP_HEIGHT
        val bottom = side - inset
        val gap = min(side * STRIP_GAP, stripWidth / strip.segments.size.coerceAtLeast(1) / 4)

        return strip.segments.mapIndexedNotNull { index, segment ->
            val width = (segment.end - segment.start) * stripWidth - if (index == strip.segments.lastIndex) 0.0 else gap
            if (width <= 0) return@mapIndexedNotNull null
            StripBar(
                left = inset + segment.start * stripWidth,
                top = bottom - height,
                width = width,
                height = height,
                fillStartTop = bottom - height * segment.fillLevel,
                fillEndTop = bottom - height * segment.endFillLevel,
                cornerRadius = min(side * STRIP_CORNER_RADIUS, width / 3),
                fillColor = if (index == strip.cueIndex) CURRENT_CUE_COLOR else OTHER_CUE_COLOR,
            )
        }
    }

    fun textTop(hasStrip: Boolean, side: Double, textHeight: Double): Double {
        val areaHeight = if (hasStrip) side * (1 - STRIP_HEIGHT - INSET) else side
        return (areaHeight - textHeight) / 2
    }
}
