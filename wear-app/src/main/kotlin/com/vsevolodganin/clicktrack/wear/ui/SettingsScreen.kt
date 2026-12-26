package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.training_screen_title
import com.vsevolodganin.clicktrack.ui.piece.soundsName
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.WearMetronome
import com.vsevolodganin.clicktrack.wear.WearMetronomeState
import org.jetbrains.compose.resources.stringResource as sharedStringResource

@Composable
fun SettingsScreen(
    state: WearMetronomeState,
    onClickTracksClick: () -> Unit,
    onPolyrhythmClick: () -> Unit,
    onTrainingClick: () -> Unit,
    onBeatCountChange: (Int) -> Unit,
    onSubdivisionClick: () -> Unit,
    onSoundsClick: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
) {
    EditList(title = stringResource(R.string.wear_menu), listState) {
        item { EditButton(stringResource(R.string.wear_click_tracks), onClick = onClickTracksClick) }
        item { EditButton(stringResource(R.string.wear_polyrhythm), onClick = onPolyrhythmClick) }
        item { EditButton(sharedStringResource(Res.string.training_screen_title), onClick = onTrainingClick) }
        item {
            BeatCountRow(state.timeSignature.noteCount, onBeatCountChange)
        }
        item {
            EditButton(stringResource(R.string.wear_subdivision), state.pattern.name(), onSubdivisionClick)
        }
        item {
            EditButton(stringResource(R.string.wear_click_sound), soundsName(state.soundsId), onSoundsClick)
        }
        item {
            SwitchButton(
                checked = state.isSoundOn && state.hasAudioOutput,
                onCheckedChange = onSoundChange,
                enabled = state.hasAudioOutput,
                modifier = Modifier.fillMaxWidth(),
                secondaryLabel = if (state.hasAudioOutput) null else noOutputLabel,
                label = { Text(stringResource(R.string.wear_sound)) },
            )
        }
        item {
            SwitchButton(
                checked = state.isVibrationOn,
                onCheckedChange = onVibrationChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.wear_vibration)) },
            )
        }
    }
}

@Composable
private fun BeatCountRow(beatCount: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { onChange(beatCount - 1) },
            enabled = beatCount > WearMetronome.BEAT_COUNT_RANGE.first,
            colors = tonalIconButtonColors(),
        ) {
            Icon(painterResource(R.drawable.ic_minus), stringResource(R.string.wear_beats_decrease))
        }
        Text(
            text = pluralStringResource(R.plurals.wear_beat_count, beatCount, beatCount),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        IconButton(
            onClick = { onChange(beatCount + 1) },
            enabled = beatCount < WearMetronome.BEAT_COUNT_RANGE.last,
            colors = tonalIconButtonColors(),
        ) {
            Icon(painterResource(R.drawable.ic_plus), stringResource(R.string.wear_beats_increase))
        }
    }
}

private val noOutputLabel: @Composable RowScope.() -> Unit = {
    Text(stringResource(R.string.wear_sound_no_output))
}
