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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_change
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_muted
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_strong
import clicktrack.multiplatform.generated.resources.metronome_beat_accent_weak
import clicktrack.multiplatform.generated.resources.metronome_beat_description
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.NoteEvent
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.defaultBeatAccent
import com.vsevolodganin.clicktrack.model.interval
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
    bpm: BeatsPerMinute,
    timeSignature: TimeSignature,
    pattern: NotePattern,
    accents: List<BeatAccent>,
    progress: PlayProgress?,
    modifier: Modifier = Modifier,
    onBeatClick: ((beatIndex: Int) -> Unit)? = null,
) {
    val beatCount = timeSignature.noteCount
    val marks = remember(pattern, beatCount) { subdivisionMarks(noteOnsetsInBeats(pattern, beatCount), beatCount) }
    val beatPosition = remember(progress, bpm, beatCount) { mutableStateOf(progress?.beatPosition(bpm, beatCount)) }

    LaunchedEffect(progress, bpm, beatCount) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            beatPosition.value = progress.beatPosition(bpm, beatCount)
        }
    }

    val gap = when {
        beatCount <= 8 -> 8.dp
        beatCount <= 16 -> 4.dp
        else -> 2.dp
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(gap),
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
            BeatAccent.STRONG -> 1f
            BeatAccent.WEAK -> 0.5f
            BeatAccent.MUTED -> 0f
        },
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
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

                drawRect(color = trackColor)

                val fillHeight = size.height * fillLevel
                drawRect(
                    color = if (isSounding) lerp(activeFillColor, idleFillColor, phase * FLASH_DECAY) else idleFillColor,
                    topLeft = Offset(0f, size.height - fillHeight),
                    size = Size(size.width, fillHeight),
                )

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

private fun PlayProgress.beatPosition(bpm: BeatsPerMinute, beatCount: Int): Double? {
    if (beatCount <= 0) return null
    val beats = realPosition / bpm.interval
    return beats.mod(beatCount.toDouble())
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

private const val MAX_ONSETS = 1024
private const val FLASH_DECAY = 0.6f
private const val HIT_MARK_SCALE = 1.6f

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    BeatIndicator(
        bpm = 90.bpm,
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
