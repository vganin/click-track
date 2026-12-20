package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_collapse
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_expand
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_hide
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_open_hint
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_options
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_start
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_stop
import clicktrack.multiplatform.generated.resources.general_metronome_click_track_title
import clicktrack.multiplatform.generated.resources.metronome
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import com.vsevolodganin.clicktrack.list.MetronomeShortcutMode
import com.vsevolodganin.clicktrack.list.MetronomeShortcutState
import com.vsevolodganin.clicktrack.list.isExpanded
import com.vsevolodganin.clicktrack.list.isPlaying
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.asTimeGiven
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MetronomeShortcut(
    state: MetronomeShortcutState,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onBpmChange: (BeatsPerMinuteOffset) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MetronomeShortcutColors.current()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (state.isExpanded) 20.dp else 16.dp),
        color = colors.container,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        if (state.isExpanded) {
            Expanded(state, colors, onTogglePlay, onBpmChange, onExpandedChange, onHide)
        } else {
            Collapsed(state, colors, onTogglePlay, onExpandedChange)
        }
    }
}

@Composable
private fun Expanded(
    state: MetronomeShortcutState,
    colors: MetronomeShortcutColors,
    onTogglePlay: () -> Unit,
    onBpmChange: (BeatsPerMinuteOffset) -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onHide: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.general_metronome_click_track_title).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = colors.secondaryContent,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onExpandedChange(false) }) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(Res.string.click_track_list_metronome_collapse),
                    tint = colors.secondaryContent,
                )
            }
            OptionsMenu(colors, onCollapse = { onExpandedChange(false) }, onHide = onHide)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(end = 12.dp),
        ) {
            OutlinedIconButton(
                onClick = { onBpmChange(BeatsPerMinuteOffset(-1)) },
                border = BorderStroke(1.dp, colors.border),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.metronome_decrease_bpm))
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .widthIn(min = 88.dp),
            ) {
                Text(
                    text = state.bpm.value.toString(),
                    fontSize = 44.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                )
                Text(
                    text = "${stringResource(Res.string.metronome_bpm_label)} · ${state.bpm.tempoMarking.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryContent,
                )
            }
            OutlinedIconButton(
                onClick = { onBpmChange(BeatsPerMinuteOffset(1)) },
                border = BorderStroke(1.dp, colors.border),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.metronome_increase_bpm))
            }
            Spacer(Modifier.weight(1f))
            PlayButton(state.isPlaying, onTogglePlay, size = 64.dp)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = state.timeSignature.label(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .background(colors.chip, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            BeatDots(state, colors)
            Text(
                text = stringResource(Res.string.click_track_list_metronome_open_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Collapsed(
    state: MetronomeShortcutState,
    colors: MetronomeShortcutColors,
    onTogglePlay: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .height(56.dp)
            .padding(start = 14.dp, end = 8.dp),
    ) {
        Icon(
            painter = painterResource(Res.drawable.metronome),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = stringResource(Res.string.general_metronome_click_track_title),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = "${state.bpm.value} ${stringResource(Res.string.metronome_bpm_label)} · ${state.timeSignature.label()}",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onExpandedChange(true) }) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.click_track_list_metronome_expand),
                tint = colors.secondaryContent,
            )
        }
        PlayButton(state.isPlaying, onTogglePlay, size = 40.dp)
    }
}

@Composable
private fun OptionsMenu(colors: MetronomeShortcutColors, onCollapse: () -> Unit, onHide: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(Res.string.click_track_list_metronome_options),
                tint = colors.secondaryContent,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.click_track_list_metronome_collapse)) },
                onClick = {
                    expanded = false
                    onCollapse()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.click_track_list_metronome_hide)) },
                onClick = {
                    expanded = false
                    onHide()
                },
            )
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, onToggle: () -> Unit, size: Dp) {
    val description = stringResource(
        if (isPlaying) Res.string.click_track_list_metronome_stop else Res.string.click_track_list_metronome_start,
    )
    FilledIconButton(
        onClick = onToggle,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = description },
    ) {
        PlayStopIcon(isPlaying = isPlaying, modifier = Modifier.size(size / 2))
    }
}

@Composable
private fun BeatDots(state: MetronomeShortcutState, colors: MetronomeShortcutColors) {
    val beatCount = state.timeSignature.noteCount
    if (beatCount <= 0) return

    val position = rememberLivePlayPosition(state.progress)
    val beatDuration = remember(state.bpm, state.timeSignature) { CueDuration.Beats(1).asTimeGiven(state.bpm, state.timeSignature) }
    val currentBeat by remember(position, beatDuration, beatCount) {
        derivedStateOf {
            position.value?.let { (it / beatDuration).toInt().mod(beatCount) }
        }
    }
    val dense = beatCount > MAX_ROOMY_BEATS

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (dense) 4.dp else 8.dp),
    ) {
        for (beatIndex in 0 until beatCount) {
            val accent = state.accents.getOrNull(beatIndex) ?: BeatAccent.WEAK
            val isCurrent = currentBeat == beatIndex
            BeatDot(accent, isCurrent, dense, colors)
        }
    }
}

@Composable
private fun BeatDot(accent: BeatAccent, isCurrent: Boolean, dense: Boolean, colors: MetronomeShortcutColors) {
    val baseSize = if (dense) 6.dp else 10.dp
    val size = if (accent == BeatAccent.STRONG) baseSize * 1.4f else baseSize
    val scale by animateFloatAsState(if (isCurrent) 1.45f else 1f)
    val restingColor = when (accent) {
        BeatAccent.STRONG -> colors.accent
        BeatAccent.WEAK -> colors.weakBeat
        BeatAccent.MUTED -> Color.Transparent
    }
    val color by animateColorAsState(if (isCurrent && accent != BeatAccent.MUTED) colors.activeBeat else restingColor)

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .background(color, CircleShape)
            .border(1.dp, if (accent == BeatAccent.MUTED) colors.weakBeat else Color.Transparent, CircleShape),
    )
}

private fun TimeSignature.label(): String = "$noteCount/$noteValue"

private const val MAX_ROOMY_BEATS = 8

private class MetronomeShortcutColors(
    val container: Color,
    val border: Color,
    val chip: Color,
    val secondaryContent: Color,
    val accent: Color,
    val weakBeat: Color,
    val activeBeat: Color,
) {
    companion object {
        @Composable
        fun current(): MetronomeShortcutColors {
            val scheme = MaterialTheme.colorScheme
            val isDark = scheme.background.luminance() < 0.5f
            val tint = scheme.primary
            return MetronomeShortcutColors(
                container = lerp(scheme.surfaceContainerHigh, tint, if (isDark) 0.10f else 0.06f),
                border = tint.copy(alpha = if (isDark) 0.35f else 0.25f),
                chip = lerp(scheme.surfaceContainerHigh, tint, if (isDark) 0.22f else 0.12f),
                secondaryContent = scheme.onSurfaceVariant,
                accent = if (isDark) lerp(tint, Color.White, 0.35f) else tint,
                weakBeat = scheme.onSurface.copy(alpha = 0.35f),
                activeBeat = if (isDark) Color.White else scheme.onSurface,
            )
        }
    }
}

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(12.dp),
    ) {
        for (mode in listOf(MetronomeShortcutMode.EXPANDED, MetronomeShortcutMode.COLLAPSED)) {
            MetronomeShortcut(
                state = MetronomeShortcutState(
                    mode = mode,
                    bpm = 120.bpm,
                    timeSignature = TimeSignature(4, 4),
                    accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.WEAK),
                    progress = null,
                ),
                onClick = {},
                onTogglePlay = {},
                onBpmChange = {},
                onExpandedChange = {},
                onHide = {},
            )
        }
    }
}
