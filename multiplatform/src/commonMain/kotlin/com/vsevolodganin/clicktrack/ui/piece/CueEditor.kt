package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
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
import com.vsevolodganin.clicktrack.model.withCount
import org.jetbrains.compose.resources.stringResource

class CueEditorStates {
    val tempo = NumberEditorState()
    val length = NumberEditorState()
}

@Composable
fun CueEditor(
    cue: Cue,
    onNameChange: (String) -> Unit,
    onBpmChange: (BeatsPerMinute) -> Unit,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onPatternChange: (NotePattern) -> Unit,
    onDurationChange: (CueDuration) -> Unit,
    onDurationTypeChange: (CueDuration.Type) -> Unit,
    editorStates: CueEditorStates,
    scrollState: ScrollState,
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
            editorState = editorStates.tempo,
        )
        MeterSettings(
            timeSignature = cue.timeSignature,
            pattern = cue.pattern,
            onTimeSignatureChange = onTimeSignatureChange,
            onSubdivisionClick = { isSubdivisionSheetOpened = true },
        )
        LengthEditor(
            duration = cue.duration,
            onDurationChange = onDurationChange,
            onDurationTypeChange = onDurationTypeChange,
            editorState = editorStates.length,
            modifier = Modifier.fillMaxWidth().keepInViewWhileEditing(editorStates.length, scrollState),
        )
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
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    ChoiceWithControl(modifier = modifier) {
        SegmentedChoice(
            options = CUE_DURATION_TYPES,
            selected = duration.type,
            onSelect = onDurationTypeChange,
            label = { it.displayName() },
        )
        Stepper(
            value = duration.displayValue(),
            onValueSet = { onDurationChange(duration.withCount(it)) },
            onDecrease = { onDurationChange(duration.steppedBy(-1)) },
            onIncrease = { onDurationChange(duration.steppedBy(1)) },
            decreaseDescription = stringResource(Res.string.edit_click_track_decrease_length),
            increaseDescription = stringResource(Res.string.edit_click_track_increase_length),
            editorState = editorState,
            format = duration.inputFormat,
            canDecrease = duration.steppedBy(-1) != duration,
        )
    }
}

@Composable
private fun ChoiceWithControl(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { (choice, control), constraints ->
        val spacing = 12.dp.roundToPx()
        val controlPlaceable = control.measure(constraints.copy(minWidth = 0))
        val availableWidth = constraints.maxWidth - spacing - controlPlaceable.width
        val neededWidth = choice.maxIntrinsicWidth(constraints.maxHeight)
        val isInOneRow = neededWidth <= availableWidth
        val choicePlaceable = choice.measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = if (isInOneRow) 204.dp.roundToPx().coerceIn(neededWidth, availableWidth) else constraints.maxWidth,
            ),
        )

        if (isInOneRow) {
            val height = maxOf(choicePlaceable.height, controlPlaceable.height)
            val start = (availableWidth - choicePlaceable.width) / 2
            layout(constraints.maxWidth, height) {
                choicePlaceable.placeRelative(start, (height - choicePlaceable.height) / 2)
                controlPlaceable.placeRelative(start + choicePlaceable.width + spacing, (height - controlPlaceable.height) / 2)
            }
        } else {
            layout(constraints.maxWidth, choicePlaceable.height + spacing + controlPlaceable.height) {
                choicePlaceable.placeRelative((constraints.maxWidth - choicePlaceable.width) / 2, 0)
                controlPlaceable.placeRelative((constraints.maxWidth - controlPlaceable.width) / 2, choicePlaceable.height + spacing)
            }
        }
    }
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
