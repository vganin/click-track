package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.vsevolodganin.clicktrack.model.barsAt
import com.vsevolodganin.clicktrack.model.nextCueIndex
import com.vsevolodganin.clicktrack.model.previousCueIndex
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.WearClickTrackState

@Composable
fun ClickTrackScreen(
    state: WearClickTrackState,
    onCueSelect: (index: Int) -> Unit,
    onTogglePlay: () -> Unit,
    onEditClick: () -> Unit,
) {
    val clickTrack = state.clickTrack
    val position = rememberWhilePlaying(state.playback, key = state) { state.position() }
    val cueIndex by remember(position) { derivedStateOf { position.value?.index } }
    val bars by remember(position) { derivedStateOf { position.value?.let(clickTrack::barsAt)?.let { it.current to it.count } } }
    val barPosition = remember(position) {
        derivedStateOf {
            if (state.playback == null) null else position.value?.let { clickTrack.barsAt(it).position.mod(1.0) }
        }
    }
    val cue = cueIndex?.let(clickTrack.cues::getOrNull)

    ScreenScaffold(timeText = {}) {
        DialBox { unit ->
            BeatRing(
                barPosition = barPosition,
                beatCount = cue?.timeSignature?.noteCount ?: 0,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
            Line(clickTrack.name, unit, size = 13, y = -58, width = 108)
            cue?.let { TempoText((it.bpm + clickTrack.tempoOffset).value, unit) }
            cueIndex?.let { index ->
                val number = stringResource(R.string.wear_cue_number, index + 1, clickTrack.cues.size)
                Line(
                    cue?.name?.takeIf(String::isNotBlank) ?: number,
                    unit,
                    size = 13,
                    y = -2,
                    width = 92,
                    MaterialTheme.colorScheme.onSurface,
                )
            }
            bars?.let { (current, count) ->
                Line(stringResource(R.string.wear_bar_number, current, count), unit, size = 12, y = 14, width = 92)
            }
            RoundButton(
                icon = SharedR.drawable.ic_notification_previous,
                description = stringResource(R.string.wear_previous_cue),
                size = unit * 40,
                onClick = { position.value?.let { onCueSelect(it.previousCueIndex()) } },
                modifier = Modifier.offset(x = unit * -49, y = unit * 40),
            )
            RoundButton(
                icon = if (state.isPlaying) SharedR.drawable.ic_notification_stop else SharedR.drawable.ic_notification_play,
                description = stringResource(if (state.isPlaying) R.string.wear_stop else R.string.wear_play),
                size = unit * 50,
                onClick = onTogglePlay,
                modifier = Modifier.offset(y = unit * 53),
                colors = IconButtonDefaults.filledIconButtonColors(),
                isEnabled = cue != null,
            )
            if (!state.isPlaying) {
                RoundButton(
                    icon = R.drawable.ic_edit,
                    description = stringResource(R.string.wear_edit),
                    size = unit * 34,
                    onClick = onEditClick,
                    modifier = Modifier.offset(x = unit * 60, y = unit * -28),
                )
            }
            val nextCueIndex = cueIndex?.let(clickTrack::nextCueIndex)
            RoundButton(
                icon = SharedR.drawable.ic_notification_next,
                description = stringResource(R.string.wear_next_cue),
                size = unit * 40,
                onClick = { nextCueIndex?.let(onCueSelect) },
                modifier = Modifier.offset(x = unit * 49, y = unit * 40),
                isEnabled = nextCueIndex != null,
            )
        }
    }
}

@Composable
private fun TempoText(bpm: Int, unit: Dp) {
    val description = stringResource(R.string.wear_tempo, bpm)
    Text(
        text = bpm.toString(),
        modifier = Modifier
            .offset(y = unit * -30)
            .semantics { contentDescription = description },
        fontSize = unit.text(38),
        fontWeight = FontWeight.Medium,
        maxLines = 1,
    )
}

@Composable
private fun Line(
    text: String,
    unit: Dp,
    size: Int,
    y: Int,
    width: Int,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Text(
        text = text,
        modifier = Modifier
            .offset(y = unit * y)
            .width(unit * width),
        color = color,
        fontSize = unit.text(size),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
