package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.metronome_screen_title
import clicktrack.multiplatform.generated.resources.now_playing_cue
import clicktrack.multiplatform.generated.resources.now_playing_metronome
import clicktrack.multiplatform.generated.resources.now_playing_polyrhythm
import clicktrack.multiplatform.generated.resources.polyrhythms_screen_title
import com.vsevolodganin.clicktrack.list.DockState
import com.vsevolodganin.clicktrack.list.isSounding
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TempoCurve
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.constantTempo
import com.vsevolodganin.clicktrack.model.startOfCue
import com.vsevolodganin.clicktrack.model.tempoText
import org.jetbrains.compose.resources.stringResource

@Composable
fun Dock(state: DockState, onClick: () -> Unit, onTogglePlay: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .height(88.dp)
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onClick)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (state) {
                        is DockState.Metronome -> MetronomeInfo(state)
                        is DockState.ClickTrack -> ClickTrackInfo(state)
                        is DockState.Polyrhythm -> PolyrhythmInfo(state)
                    }
                }

                AnimatedVisibility(visible = state is DockState.ClickTrack) {
                    IconButton(onClick = onStop, modifier = Modifier.padding(end = 14.dp)) {
                        Icon(imageVector = Icons.Default.Stop, contentDescription = stringResource(Res.string.general_stop))
                    }
                }

                PlayButton(state = state, onClick = onTogglePlay)
            }
        }
    }
}

@Composable
private fun PlayButton(state: DockState, onClick: () -> Unit) {
    val description = stringResource(
        when {
            !state.isSounding -> Res.string.general_play
            state is DockState.ClickTrack -> Res.string.general_pause
            else -> Res.string.general_stop
        },
    )
    val modifier = Modifier
        .size(56.dp)
        .semantics { contentDescription = description }

    if (state is DockState.ClickTrack) {
        PlayPauseButton(isPlaying = state.isSounding, onToggle = onClick, modifier = modifier)
    } else {
        PlayStopButton(isPlaying = state.isSounding, onToggle = onClick, modifier = modifier)
    }
}

@Composable
private fun MetronomeInfo(state: DockState.Metronome) {
    MiniBeats(
        tempoCurve = constantTempo(state.bpm),
        timeSignature = state.timeSignature,
        accents = state.accents,
        progress = state.progress,
    )
    Info(
        title = stringResource(Res.string.metronome_screen_title),
        description = stringResource(
            Res.string.now_playing_metronome,
            state.bpm.value,
            state.timeSignature.noteCount,
            state.timeSignature.noteValue,
        ),
    )
}

@Composable
private fun ClickTrackInfo(state: DockState.ClickTrack) {
    val clickTrack = state.clickTrack.value
    val cueIndex = rememberCurrentCueIndex(clickTrack, state.progress)
    val cue = clickTrack.cues.getOrNull(cueIndex) ?: return

    MiniBeats(
        tempoCurve = remember(cue, clickTrack.tempoOffset) { cue.tempoCurve(clickTrack.tempoOffset) },
        timeSignature = cue.timeSignature,
        accents = emptyList(),
        progress = state.progress.since(clickTrack.startOfCue(cueIndex)),
    )
    Info(
        title = clickTrack.name,
        description = stringResource(
            Res.string.now_playing_cue,
            clickTrack.cueDisplayName(cueIndex),
            cue.tempoText(clickTrack.tempoOffset),
        ),
    )
}

@Composable
private fun PolyrhythmInfo(state: DockState.Polyrhythm) {
    val polyrhythm = state.polyrhythm
    MiniBeats(
        tempoCurve = constantTempo(polyrhythm.bpm),
        timeSignature = TimeSignature(polyrhythm.layer1, 4),
        accents = emptyList(),
        progress = state.progress,
    )
    Info(
        title = stringResource(Res.string.polyrhythms_screen_title),
        description = stringResource(Res.string.now_playing_polyrhythm, polyrhythm.layer1, polyrhythm.layer2),
    )
}

@Composable
private fun MiniBeats(tempoCurve: TempoCurve, timeSignature: TimeSignature, accents: List<BeatAccent>, progress: PlayProgress?) {
    BeatIndicator(
        tempoCurve = tempoCurve,
        timeSignature = timeSignature,
        pattern = NotePattern.STRAIGHT_X1,
        accents = accents,
        progress = progress,
        modifier = Modifier
            .size(width = 56.dp, height = 44.dp)
            .clearAndSetSemantics {},
        spacing = if (timeSignature.noteCount <= 8) 3.dp else 1.dp,
        areMarksVisible = false,
    )
}

@Composable
private fun Info(title: String, description: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
