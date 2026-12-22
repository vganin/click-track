package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_bpm_edit
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.stringResource

enum class TempoControlSize(internal val buttonSize: Dp, internal val spacing: Dp) {
    SMALL(buttonSize = 44.dp, spacing = 4.dp),
    MEDIUM(buttonSize = 56.dp, spacing = 4.dp),
    LARGE(buttonSize = 56.dp, spacing = 16.dp),
}

@Composable
fun TempoControl(
    bpm: BeatsPerMinute,
    onBpmChange: (BeatsPerMinuteOffset) -> Unit,
    onBpmSet: (BeatsPerMinute) -> Unit,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
    size: TempoControlSize = TempoControlSize.LARGE,
    step: Int = 1,
    range: IntRange = BeatsPerMinute.VALID_TEMPO_RANGE,
) {
    NumberControl(
        text = bpm.value.toString(),
        onNumberSet = { onBpmSet(it.coerceIn(range).bpm) },
        onDecrease = { onBpmChange(BeatsPerMinuteOffset((bpm.value - step).coerceIn(range) - bpm.value)) },
        onIncrease = { onBpmChange(BeatsPerMinuteOffset((bpm.value + step).coerceIn(range) - bpm.value)) },
        decreaseDescription = stringResource(Res.string.metronome_decrease_bpm),
        increaseDescription = stringResource(Res.string.metronome_increase_bpm),
        editDescription = stringResource(Res.string.metronome_bpm_edit),
        editorState = editorState,
        textStyle = when (size) {
            TempoControlSize.LARGE -> MaterialTheme.typography.displayLarge
            TempoControlSize.MEDIUM -> MaterialTheme.typography.headlineSmall
            TempoControlSize.SMALL -> MaterialTheme.typography.titleLarge
        },
        modifier = modifier,
        canDecrease = bpm.value > range.first,
        canIncrease = bpm.value < range.last,
        buttonSize = size.buttonSize,
        spacing = size.spacing,
        numberPadding = 8.dp,
        label = when (size) {
            TempoControlSize.LARGE -> "${stringResource(Res.string.metronome_bpm_label)} · ${bpm.tempoMarking.displayName}"
            TempoControlSize.MEDIUM -> stringResource(Res.string.metronome_bpm_label)
            TempoControlSize.SMALL -> null
        },
    )
}

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    Column {
        for (size in TempoControlSize.entries) {
            TempoControl(
                bpm = 90.bpm,
                onBpmChange = {},
                onBpmSet = {},
                editorState = remember { NumberEditorState() },
                size = size,
            )
        }
    }
}
