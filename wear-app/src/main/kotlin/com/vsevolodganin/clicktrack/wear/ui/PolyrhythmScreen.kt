package com.vsevolodganin.clicktrack.wear.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TextButtonDefaults
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.WearPolyrhythmState

@Composable
fun PolyrhythmScreen(
    state: WearPolyrhythmState,
    onTempoChange: (difference: Int) -> Unit,
    onLayer1Change: (difference: Int) -> Unit,
    onLayer2Change: (difference: Int) -> Unit,
    onTogglePlay: () -> Unit,
    initialValue: PolyrhythmValue = PolyrhythmValue.TEMPO,
) {
    var editedValue by rememberSaveable { mutableStateOf(initialValue) }
    val onChange = when (editedValue) {
        PolyrhythmValue.TEMPO -> onTempoChange
        PolyrhythmValue.LAYER_1 -> onLayer1Change
        PolyrhythmValue.LAYER_2 -> onLayer2Change
    }

    ScreenScaffold(timeText = {}) {
        DialBox(modifier = Modifier.valueRotary(areTicksOn = !state.isPlaying, onChange = onChange)) { unit ->
            PolyrhythmRings(
                polyrhythm = state.polyrhythm,
                playback = state.playback,
                modifier = Modifier.fillMaxSize(),
            )

            @Composable
            fun ValueButton(value: PolyrhythmValue, size: DpSize, modifier: Modifier) = ValueButton(
                value = value,
                number = value.of(state.polyrhythm),
                isEdited = editedValue == value,
                unit = unit,
                onClick = { editedValue = value },
                modifier = modifier.size(size),
            )

            ValueButton(PolyrhythmValue.TEMPO, DpSize(unit * 52, unit * 32), Modifier.offset(y = unit * -56))
            ValueButton(PolyrhythmValue.LAYER_1, DpSize(unit * 38, unit * 38), Modifier.offset(x = unit * -48, y = unit * 36))
            ValueButton(PolyrhythmValue.LAYER_2, DpSize(unit * 38, unit * 38), Modifier.offset(x = unit * 48, y = unit * 36))
            EditedNumber(editedValue, state.polyrhythm, unit)
            RoundButton(
                icon = R.drawable.ic_minus,
                description = stringResource(R.string.wear_value_decrease),
                size = unit * 38,
                onClick = { onChange(-1) },
                modifier = Modifier.offset(x = unit * -58, y = unit * -14),
            )
            RoundButton(
                icon = R.drawable.ic_plus,
                description = stringResource(R.string.wear_value_increase),
                size = unit * 38,
                onClick = { onChange(1) },
                modifier = Modifier.offset(x = unit * 58, y = unit * -14),
            )
            RoundButton(
                icon = if (state.isPlaying) SharedR.drawable.ic_notification_stop else SharedR.drawable.ic_notification_play,
                description = stringResource(if (state.isPlaying) R.string.wear_stop else R.string.wear_play),
                size = unit * 50,
                onClick = onTogglePlay,
                modifier = Modifier.offset(y = unit * 49),
                colors = IconButtonDefaults.filledIconButtonColors(),
            )
        }
    }
}

enum class PolyrhythmValue(@StringRes val label: Int) {
    TEMPO(R.string.wear_bpm),
    LAYER_1(R.string.wear_outer_ring),
    LAYER_2(R.string.wear_inner_ring),
}

private fun PolyrhythmValue.of(polyrhythm: TwoLayerPolyrhythm): Int = when (this) {
    PolyrhythmValue.TEMPO -> polyrhythm.bpm.value
    PolyrhythmValue.LAYER_1 -> polyrhythm.layer1
    PolyrhythmValue.LAYER_2 -> polyrhythm.layer2
}

@Composable
private fun EditedNumber(value: PolyrhythmValue, polyrhythm: TwoLayerPolyrhythm, unit: Dp) {
    Text(
        text = value.of(polyrhythm).toString(),
        modifier = Modifier.offset(y = unit * -18),
        fontSize = unit.text(40),
        fontWeight = FontWeight.Medium,
        maxLines = 1,
    )
    Text(
        text = stringResource(value.label),
        modifier = Modifier.offset(y = unit * 11),
        fontSize = unit.text(12),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun ValueButton(
    value: PolyrhythmValue,
    number: Int,
    isEdited: Boolean,
    unit: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = "${stringResource(value.label)}, $number"
    TextButton(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = description
            selected = isEdited
        },
        colors = if (isEdited) {
            TextButtonDefaults.textButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        } else {
            TextButtonDefaults.filledTonalTextButtonColors()
        },
    ) {
        Text(
            text = number.toString(),
            fontSize = unit.text(16),
            maxLines = 1,
        )
    }
}
