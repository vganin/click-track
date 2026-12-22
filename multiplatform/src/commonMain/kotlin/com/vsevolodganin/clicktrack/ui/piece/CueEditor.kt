package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_duration_beats
import clicktrack.multiplatform.generated.resources.cue_duration_measures
import clicktrack.multiplatform.generated.resources.cue_duration_time
import clicktrack.multiplatform.generated.resources.edit_click_track_cue_name
import clicktrack.multiplatform.generated.resources.edit_click_track_decrease_length
import clicktrack.multiplatform.generated.resources.edit_click_track_increase_length
import clicktrack.multiplatform.generated.resources.metronome_subdivision
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.steppedBy
import com.vsevolodganin.clicktrack.utils.time.toClockString
import org.jetbrains.compose.resources.stringResource

@Composable
fun CueEditor(
    cue: Cue,
    onNameChange: (String) -> Unit,
    onBpmChange: (BeatsPerMinute) -> Unit,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onPatternChange: (NotePattern) -> Unit,
    onDurationChange: (CueDuration) -> Unit,
    onDurationTypeChange: (CueDuration.Type) -> Unit,
    tempoEditorState: TempoEditorState,
    modifier: Modifier = Modifier,
) {
    var isSubdivisionSheetOpened by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TextField(
            value = cue.name.orEmpty(),
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.edit_click_track_cue_name)) },
            textStyle = MaterialTheme.typography.titleLarge,
            singleLine = true,
            colors = plainTextFieldColors(),
        )
        TempoControl(
            bpm = cue.bpm,
            onBpmChange = { onBpmChange(cue.bpm + it) },
            onBpmSet = onBpmChange,
            editorState = tempoEditorState,
        )
        MeterSettings(
            timeSignature = cue.timeSignature,
            pattern = cue.pattern,
            onTimeSignatureChange = onTimeSignatureChange,
            onSubdivisionClick = { isSubdivisionSheetOpened = true },
        )
        LengthEditor(duration = cue.duration, onDurationChange = onDurationChange, onDurationTypeChange = onDurationTypeChange)
    }

    if (isSubdivisionSheetOpened) {
        SubdivisionSheet(
            pattern = cue.pattern,
            timeSignature = cue.timeSignature,
            onPatternChange = onPatternChange,
            onDismiss = { isSubdivisionSheetOpened = false },
        )
    }
}

@Composable
private fun LengthEditor(
    duration: CueDuration,
    onDurationChange: (CueDuration) -> Unit,
    onDurationTypeChange: (CueDuration.Type) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SegmentedChoice(
            options = listOf(CueDuration.Type.MEASURES, CueDuration.Type.BEATS, CueDuration.Type.TIME),
            selected = duration.type,
            onSelect = onDurationTypeChange,
            label = { stringResource(it.label) },
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 204.dp),
        )
        Stepper(
            value = when (duration) {
                is CueDuration.Beats -> duration.value.toString()
                is CueDuration.Measures -> duration.value.toString()
                is CueDuration.Time -> duration.value.toClockString()
            },
            onDecrease = { onDurationChange(duration.steppedBy(-1)) },
            onIncrease = { onDurationChange(duration.steppedBy(1)) },
            decreaseDescription = stringResource(Res.string.edit_click_track_decrease_length),
            increaseDescription = stringResource(Res.string.edit_click_track_increase_length),
            canDecrease = duration.steppedBy(-1) != duration,
        )
    }
}

private val CueDuration.Type.label
    get() = when (this) {
        CueDuration.Type.MEASURES -> Res.string.cue_duration_measures
        CueDuration.Type.BEATS -> Res.string.cue_duration_beats
        CueDuration.Type.TIME -> Res.string.cue_duration_time
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubdivisionSheet(
    pattern: NotePattern,
    timeSignature: TimeSignature,
    onPatternChange: (NotePattern) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(text = stringResource(Res.string.metronome_subdivision), style = MaterialTheme.typography.titleLarge)
            SubdivisionsChooser(
                pattern = pattern,
                timeSignature = timeSignature,
                onSubdivisionChoose = {
                    onPatternChange(it)
                    onDismiss()
                },
                alwaysExpanded = true,
            )
        }
    }
}
