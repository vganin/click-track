package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TextButtonDefaults
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.wear.CueValue
import com.vsevolodganin.clicktrack.wear.R
import kotlin.time.Duration

@Composable
fun EditClickTrackScreen(
    clickTrack: ClickTrack,
    onNameClick: () -> Unit,
    onLoopChange: (Boolean) -> Unit,
    onCueClick: (index: Int) -> Unit,
    onCueAdd: () -> Unit,
    onDelete: () -> Unit,
) {
    var isDeleteDialogShown by remember { mutableStateOf(false) }

    EditList(title = stringResource(R.string.wear_edit)) {
        item { EditButton(stringResource(R.string.wear_name), clickTrack.name, onNameClick) }
        items(clickTrack.cues.size) { index ->
            val cue = clickTrack.cues[index]
            EditButton(cue.title(index), cue.summary(), onClick = { onCueClick(index) })
        }
        item { EditButton(stringResource(R.string.wear_add_cue), onClick = onCueAdd) }
        item {
            SwitchButton(
                checked = clickTrack.loop,
                onCheckedChange = onLoopChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.wear_loop)) },
            )
        }
        item { EditButton(stringResource(R.string.wear_delete_click_track), onClick = { isDeleteDialogShown = true }) }
    }

    DeleteDialog(
        isShown = isDeleteDialogShown,
        name = clickTrack.name,
        onDismiss = { isDeleteDialogShown = false },
        onConfirm = {
            isDeleteDialogShown = false
            onDelete()
        },
    )
}

@Composable
fun EditCueScreen(
    clickTrack: ClickTrack,
    index: Int,
    onNameClick: () -> Unit,
    onValueClick: (CueValue) -> Unit,
    onSubdivisionClick: () -> Unit,
    onMove: (to: Int) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
) {
    val cue = clickTrack.cues.getOrNull(index) ?: return
    EditList(title = stringResource(R.string.wear_cue_number, index + 1, clickTrack.cues.size), listState) {
        item { EditButton(stringResource(R.string.wear_tempo_title), cue.tempoText(), onClick = { onValueClick(CueValue.TEMPO) }) }
        item {
            EditButton(
                label = stringResource(R.string.wear_time_signature),
                value = cue.timeSignatureText(),
                onClick = { onValueClick(CueValue.TIME_SIGNATURE) },
            )
        }
        item { EditButton(stringResource(R.string.wear_subdivision), cue.pattern.name(), onSubdivisionClick) }
        item { EditButton(stringResource(R.string.wear_length), cue.duration.text(), onClick = { onValueClick(CueValue.LENGTH) }) }
        item { EditButton(stringResource(R.string.wear_name), cue.name.orEmpty().ifBlank { "–" }, onNameClick) }
        if (index > 0) {
            item { EditButton(stringResource(R.string.wear_move_earlier), onClick = { onMove(index - 1) }) }
        }
        if (index < clickTrack.cues.lastIndex) {
            item { EditButton(stringResource(R.string.wear_move_later), onClick = { onMove(index + 1) }) }
        }
        item { EditButton(stringResource(R.string.wear_duplicate), onClick = onDuplicate) }
        if (clickTrack.cues.size > 1) {
            item { EditButton(stringResource(R.string.wear_delete), onClick = onDelete) }
        }
    }
}

@Composable
fun EditValueScreen(cue: Cue, value: CueValue, onChange: (difference: Int) -> Unit, onModeClick: () -> Unit) = ValueScreen(
    title = stringResource(value.title),
    number = when (value) {
        CueValue.TEMPO -> cue.bpm.value.toString()
        CueValue.TIME_SIGNATURE -> cue.timeSignature.noteCount.toString()
        CueValue.LENGTH -> cue.duration.number()
    },
    mode = when (value) {
        CueValue.TEMPO -> tapMode()
        CueValue.TIME_SIGNATURE -> ValueMode(
            label = "/ ${cue.timeSignature.noteValue}",
            description = stringResource(R.string.wear_note_value, cue.timeSignature.noteValue),
        )
        CueValue.LENGTH -> cue.duration.unitMode()
    },
    onChange = onChange,
    onModeClick = onModeClick,
)

internal class ValueMode(val label: String, val description: String = label)

@Composable
internal fun tapMode() = ValueMode(stringResource(R.string.wear_tap), stringResource(R.string.wear_tap_description))

@Composable
internal fun CueDuration.unitMode() = ValueMode(unit(), stringResource(R.string.wear_length_unit, unit()))

@Composable
internal fun ValueScreen(
    title: String,
    number: String,
    mode: ValueMode?,
    onChange: (difference: Int) -> Unit,
    onModeClick: () -> Unit,
) {
    ScreenScaffold(timeText = {}) {
        DialBox(modifier = Modifier.valueRotary(areTicksOn = true, onChange = onChange)) { unit ->
            Text(
                text = title,
                modifier = Modifier.offset(y = unit * -56),
                fontSize = unit.text(14),
                maxLines = 1,
            )
            Text(
                text = number,
                modifier = Modifier.offset(y = unit * -8),
                fontSize = unit.text(numberSize(number)),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            RoundButton(
                icon = R.drawable.ic_minus,
                description = stringResource(R.string.wear_value_decrease),
                size = unit * 40,
                onClick = { onChange(-1) },
                modifier = Modifier.offset(x = unit * -64, y = unit * -6),
            )
            RoundButton(
                icon = R.drawable.ic_plus,
                description = stringResource(R.string.wear_value_increase),
                size = unit * 40,
                onClick = { onChange(1) },
                modifier = Modifier.offset(x = unit * 64, y = unit * -6),
            )
            if (mode != null) {
                TextButton(
                    onClick = onModeClick,
                    modifier = Modifier
                        .offset(y = unit * 48)
                        .size(DpSize(unit * 88, unit * 40))
                        .semantics { contentDescription = mode.description },
                    colors = TextButtonDefaults.filledTonalTextButtonColors(),
                ) {
                    Text(
                        text = mode.label,
                        fontSize = unit.text(if (mode.label.length > 10) 12 else 14),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun EditList(
    title: String,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    content: TransformingLazyColumnScope.() -> Unit,
) {
    ScreenScaffold(listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item {
                ListHeader { Text(title, textAlign = TextAlign.Center) }
            }
            content()
        }
    }
}

@Composable
internal fun EditButton(label: String, value: String? = null, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        secondaryLabel = value?.let { { Text(it, maxLines = 2, overflow = TextOverflow.Ellipsis) } },
        label = { Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis) },
    )
}

@Composable
private fun DeleteDialog(isShown: Boolean, name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        visible = isShown,
        onDismissRequest = onDismiss,
        confirmButton = { AlertDialogDefaults.ConfirmButton(onClick = onConfirm) },
        dismissButton = { AlertDialogDefaults.DismissButton(onClick = onDismiss) },
        title = { Text(stringResource(R.string.wear_delete_confirmation, name), textAlign = TextAlign.Center) },
    )
}

private val CueValue.title: Int
    get() = when (this) {
        CueValue.TEMPO -> R.string.wear_tempo_title
        CueValue.TIME_SIGNATURE -> R.string.wear_time_signature
        CueValue.LENGTH -> R.string.wear_length
    }

@Composable
private fun Cue.title(index: Int): String = name?.takeIf(String::isNotBlank) ?: stringResource(R.string.wear_cue, index + 1)

@Composable
private fun Cue.summary(): String = "${tempoText()}, ${timeSignatureText()}, ${duration.text()}"

@Composable
private fun Cue.tempoText(): String = stringResource(R.string.wear_tempo, bpm.value)

private fun Cue.timeSignatureText(): String = "${timeSignature.noteCount}/${timeSignature.noteValue}"

internal fun CueDuration.number(): String = when (this) {
    is CueDuration.Beats -> value.toString()
    is CueDuration.Measures -> value.toString()
    is CueDuration.Time -> value.clockText()
}

@Composable
private fun CueDuration.unit(): String = stringResource(
    when (this) {
        is CueDuration.Beats -> R.string.wear_beats
        is CueDuration.Measures -> R.string.wear_bars
        is CueDuration.Time -> R.string.wear_time
    },
)

@Composable
internal fun CueDuration.text(): String = when (this) {
    is CueDuration.Beats -> pluralStringResource(R.plurals.wear_beat_count, value, value)
    is CueDuration.Measures -> pluralStringResource(R.plurals.wear_bar_count, value, value)
    is CueDuration.Time -> number()
}

internal fun Duration.clockText(): String = toComponents { hours, minutes, seconds, _ ->
    val secondsText = seconds.toString().padStart(2, '0')
    if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$secondsText" else "$minutes:$secondsText"
}

private fun numberSize(number: String): Int = when (number.length) {
    in 0..3 -> 44
    in 4..5 -> 32
    else -> 18
}
