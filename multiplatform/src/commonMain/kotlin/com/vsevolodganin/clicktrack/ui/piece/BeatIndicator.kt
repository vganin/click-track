package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_change
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_muted
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_strong
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_weak
import clicktrack.multiplatform.generated.resources.metronome_beat_description
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.NoteEvent
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TempoCurve
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.constantTempo
import com.vsevolodganin.clicktrack.model.defaultBeatAccent
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.math.Rational
import com.vsevolodganin.clicktrack.utils.math.ZERO
import com.vsevolodganin.clicktrack.utils.math.compareTo
import com.vsevolodganin.clicktrack.utils.math.plus
import com.vsevolodganin.clicktrack.utils.math.toRational
import kotlin.math.floor
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import org.jetbrains.compose.resources.stringResource

@Composable
fun BeatIndicator(
    tempoCurve: TempoCurve,
    timeSignature: TimeSignature,
    pattern: NotePattern,
    accents: List<BeatAccent>,
    progress: PlayProgress?,
    modifier: Modifier = Modifier,
    spacing: Dp = when {
        timeSignature.noteCount <= 8 -> 8.dp
        timeSignature.noteCount <= 16 -> 4.dp
        else -> 2.dp
    },
    areMarksVisible: Boolean = true,
    onBeatClick: ((beatIndex: Int) -> Unit)? = null,
) {
    val beatCount = timeSignature.noteCount
    val marks = remember(pattern, beatCount, areMarksVisible) {
        if (areMarksVisible) subdivisionMarks(noteOnsetsInBeats(pattern, beatCount), beatCount) else emptyList()
    }
    val beatPosition = remember(progress, tempoCurve, beatCount) { mutableStateOf(progress?.beatPosition(tempoCurve, beatCount)) }

    LaunchedEffect(progress, tempoCurve, beatCount) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            beatPosition.value = progress.beatPosition(tempoCurve, beatCount)
        }
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
    ) {
        for (beatIndex in 0 until beatCount) {
            BeatCell(
                beatIndex = beatIndex,
                accent = accents.getOrNull(beatIndex) ?: defaultBeatAccent(beatIndex),
                beatCount = beatCount,
                marks = marks.filter { floor(it.onset).toInt() == beatIndex },
                beatPosition = beatPosition,
                onClick = onBeatClick?.let { { it(beatIndex) } },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun BeatCell(
    beatIndex: Int,
    accent: BeatAccent,
    beatCount: Int,
    marks: List<SubdivisionMark>,
    beatPosition: State<Double?>,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val fillLevel by animateFloatAsState(
        targetValue = when (accent) {
            BeatAccent.STRONG -> 2f
            BeatAccent.WEAK -> 1f
            BeatAccent.MUTED -> 0f
        },
    )
    val outlineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val idleFillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val activeFillColor = MaterialTheme.colorScheme.primary
    val markColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (accent == BeatAccent.MUTED) 0.15f else 0.4f)
    val activeMarkColor = MaterialTheme.colorScheme.onPrimary

    val description = stringResource(
        Res.string.metronome_beat_description,
        beatIndex + 1,
        stringResource(
            when (accent) {
                BeatAccent.STRONG -> Res.string.metronome_beat_accent_strong
                BeatAccent.WEAK -> Res.string.metronome_beat_accent_weak
                BeatAccent.MUTED -> Res.string.metronome_beat_accent_muted
            },
        ),
    )
    val clickLabel = stringResource(Res.string.metronome_beat_accent_change)
    val hapticFeedback = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CellCornerSize))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = description }
            .drawBehind {
                val position = beatPosition.value
                val isCurrent = position != null && floor(position).toInt() == beatIndex
                val phase = if (isCurrent) (position - floor(position)).toFloat() else 0f
                val isSounding = isCurrent && accent != BeatAccent.MUTED

                val fillColor = if (isSounding) lerp(activeFillColor, idleFillColor, phase * FLASH_DECAY) else idleFillColor
                if (onClick != null) {
                    drawSegment(isTop = true, fill = (fillLevel - 1f).coerceIn(0f, 1f), fillColor = fillColor, outlineColor = outlineColor)
                    drawSegment(isTop = false, fill = fillLevel.coerceIn(0f, 1f), fillColor = fillColor, outlineColor = outlineColor)
                } else {
                    val fillHeight = size.height * fillLevel / 2
                    drawRect(color = trackColor)
                    drawRect(color = fillColor, topLeft = Offset(0f, size.height - fillHeight), size = Size(size.width, fillHeight))
                }

                val markInset = min(10.dp.toPx(), size.width / 4)
                val markRadius = min(3.dp.toPx(), size.width / 12)
                for (mark in marks) {
                    val fraction = (mark.onset - beatIndex).toFloat()
                    drawCircle(
                        color = if (isSounding) activeMarkColor else markColor,
                        radius = markRadius * mark.scaleAt(position, beatCount),
                        center = Offset(
                            x = markInset + fraction * (size.width - markInset * 2),
                            y = size.height - markInset,
                        ),
                    )
                }
            },
    )
}

private fun DrawScope.drawSegment(isTop: Boolean, fill: Float, fillColor: Color, outlineColor: Color) {
    val gap = SEGMENT_GAP.toPx()
    val segmentSize = Size(size.width, (size.height - gap) / 2)
    val topLeft = Offset(0f, if (isTop) 0f else segmentSize.height + gap)
    val outer = CellCornerSize.toPx(size, this)
    val inner = min(SEGMENT_INNER_CORNER_RADIUS.toPx(), outer)

    fun shape(inset: Float): Path {
        val outerRadius = CornerRadius((outer - inset).coerceAtLeast(0f))
        val innerRadius = CornerRadius((inner - inset).coerceAtLeast(0f))
        return Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(topLeft, segmentSize).deflate(inset),
                    topLeft = if (isTop) outerRadius else innerRadius,
                    topRight = if (isTop) outerRadius else innerRadius,
                    bottomRight = if (isTop) innerRadius else outerRadius,
                    bottomLeft = if (isTop) innerRadius else outerRadius,
                ),
            )
        }
    }

    if (fill > 0f) {
        drawPath(path = shape(inset = 0f), color = fillColor, alpha = fill)
    }
    if (fill < 1f) {
        val strokeWidth = SEGMENT_OUTLINE_WIDTH.toPx()
        drawPath(path = shape(inset = strokeWidth / 2), color = outlineColor, alpha = 1f - fill, style = Stroke(strokeWidth))
    }
}

private class SubdivisionMark(val onset: Double, val span: Double) {
    fun scaleAt(position: Double?, beatCount: Int): Float {
        position ?: return 1f
        val elapsed = (position - onset).mod(beatCount.toDouble())
        if (elapsed >= span) return 1f
        val decay = (elapsed / span).toFloat() * FLASH_DECAY
        return 1f + (HIT_MARK_SCALE - 1f) * (1f - decay)
    }
}

private fun subdivisionMarks(onsets: List<Double>, beatCount: Int): List<SubdivisionMark> {
    return onsets.mapIndexed { index, onset ->
        val next = onsets.getOrNull(index + 1) ?: (onsets.first() + beatCount)
        SubdivisionMark(onset = onset, span = next - onset)
    }
}

private fun PlayProgress.beatPosition(tempoCurve: TempoCurve, beatCount: Int): Double? {
    if (beatCount <= 0) return null
    return tempoCurve.beatsAt(realPosition).mod(beatCount.toDouble())
}

private fun noteOnsetsInBeats(pattern: NotePattern, beatCount: Int): List<Double> {
    val events = pattern.events
    if (events.isEmpty() || beatCount <= 0) return emptyList()
    val end = beatCount.toRational()
    return buildList {
        var position = Rational.ZERO
        var index = 0
        while (position < end && index < MAX_ONSETS) {
            val event = events[index % events.size]
            if (event.type == NoteEvent.Type.NOTE) add(position.numerator.toDouble() / position.denominator)
            position += event.length
            index++
        }
    }
}

private object CellCornerSize : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = min(with(density) { 12.dp.toPx() }, shapeSize.width / 4)
}

private val SEGMENT_INNER_CORNER_RADIUS = 4.dp
private val SEGMENT_GAP = 3.dp
private val SEGMENT_OUTLINE_WIDTH = 1.5.dp
private const val MAX_ONSETS = 1024
private const val FLASH_DECAY = 0.6f
private const val HIT_MARK_SCALE = 1.6f

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BeatIndicator(
        tempoCurve = constantTempo(90.bpm),
        timeSignature = TimeSignature(4, 4),
        pattern = NotePattern.TRIPLET_X2,
        accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.WEAK),
        progress = PlayProgress(800.milliseconds, isPaused = true),
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .height(112.dp),
    )
}
