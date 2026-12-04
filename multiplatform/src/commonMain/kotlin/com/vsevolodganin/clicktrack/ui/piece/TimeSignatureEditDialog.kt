package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_ok
import clicktrack.multiplatform.generated.resources.time_signature_description_eighth
import clicktrack.multiplatform.generated.resources.time_signature_description_half
import clicktrack.multiplatform.generated.resources.time_signature_description_quarter
import clicktrack.multiplatform.generated.resources.time_signature_description_sixteenth
import clicktrack.multiplatform.generated.resources.time_signature_description_thirty_second
import clicktrack.multiplatform.generated.resources.time_signature_description_whole
import clicktrack.multiplatform.generated.resources.time_signature_edit_dialog_title
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TimeSignatureEditDialog(
    value: TimeSignature,
    onValueChange: (TimeSignature) -> Unit,
    onDismissRequest: () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        TimeSignatureEditDialogContent(
            initialValue = value,
            onConfirm = {
                onValueChange(it)
                onDismissRequest()
            },
            onCancel = onDismissRequest,
        )
    }
}

@Composable
fun TimeSignatureEditDialogContent(
    initialValue: TimeSignature,
    onConfirm: (TimeSignature) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var noteCount by rememberSaveable(initialValue) { mutableIntStateOf(initialValue.noteCount) }
    var noteValue by rememberSaveable(initialValue) { mutableIntStateOf(initialValue.noteValue) }
    val value = TimeSignature(noteCount, noteValue)
    val onValueChange = { newValue: TimeSignature ->
        noteCount = newValue.noteCount
        noteValue = newValue.noteValue
    }

    BoxWithConstraints(modifier = modifier) {
        val isCompactHeight = maxHeight < CompactHeightThreshold

        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = if (isCompactHeight) 600.dp else 400.dp),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.time_signature_edit_dialog_title),
                    style = MaterialTheme.typography.headlineSmall,
                )

                Spacer(Modifier.height(20.dp))

                if (isCompactHeight) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            PresetGrid(value = value, onValueChange = onValueChange)
                            Spacer(Modifier.height(16.dp))
                            Description(value)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            TimeSignaturePicker(value = value, onValueChange = onValueChange)
                        }
                    }
                } else {
                    PresetGrid(value = value, onValueChange = onValueChange)
                    Spacer(Modifier.height(12.dp))
                    TimeSignaturePicker(value = value, onValueChange = onValueChange)
                    Description(value)
                }

                Spacer(Modifier.height(16.dp))

                DialogButtons(
                    onCancel = onCancel,
                    onConfirm = { onConfirm(value) },
                )
            }
        }
    }
}

@Composable
private fun Description(value: TimeSignature) {
    Text(
        text = description(value),
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun DialogButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
    ) {
        TextButton(onClick = onCancel) {
            Text(stringResource(Res.string.general_cancel).uppercase())
        }
        TextButton(onClick = onConfirm) {
            Text(stringResource(Res.string.general_ok).uppercase())
        }
    }
}

@Composable
private fun PresetGrid(
    value: TimeSignature,
    onValueChange: (TimeSignature) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Presets.chunked(PRESETS_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { preset ->
                    PresetChip(
                        preset = preset,
                        isSelected = preset == value,
                        onClick = { onValueChange(preset) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    preset: TimeSignature,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(if (isSelected) colors.primary else colors.primary.copy(alpha = 0f))
    val contentColor by animateColorAsState(if (isSelected) colors.onPrimary else colors.onSurface)
    val borderColor by animateColorAsState(if (isSelected) colors.primary else colors.outline)
    val shape = MaterialTheme.shapes.small

    Box(
        modifier = modifier
            .height(36.dp)
            .background(containerColor, shape)
            .border(1.dp, borderColor, shape)
            .clip(shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${preset.noteCount}/${preset.noteValue}",
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun TimeSignaturePicker(
    value: TimeSignature,
    onValueChange: (TimeSignature) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PickerHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PickerItemHeight)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), MaterialTheme.shapes.small),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberWheel(
                value = value.noteCount,
                items = NoteCounts,
                onValueChange = { onValueChange(value.copy(noteCount = it)) },
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )

            Text(
                text = "/",
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
            )

            NumberWheel(
                value = value.noteValue,
                items = NoteValues,
                onValueChange = { onValueChange(value.copy(noteValue = it)) },
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NumberWheel(
    value: Int,
    items: List<Int>,
    onValueChange: (Int) -> Unit,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
) {
    WheelPicker(
        selectedIndex = items.indexOf(value).coerceIn(items.indices),
        items = items,
        onItemSelect = { _, item -> onValueChange(item) },
        modifier = modifier.fillMaxSize(),
    ) { _, item, isSelected, closenessToSelection ->
        NumberWheelItem(
            item = item,
            isSelected = isSelected,
            closenessToSelection = closenessToSelection,
            textAlign = textAlign,
            onClick = { onValueChange(item) },
        )
    }
}

@Composable
private fun LazyItemScope.NumberWheelItem(
    item: Int,
    isSelected: Boolean,
    closenessToSelection: Float,
    textAlign: TextAlign,
    onClick: () -> Unit,
) {
    val easedClosenessToSelection = EaseOutQuad.transform(closenessToSelection.coerceIn(0f, 1f))
    val scale = lerp(0.6f, 1f, easedClosenessToSelection)
    val color by animateColorAsState(
        if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Box(
        modifier = Modifier
            .fillParentMaxWidth()
            .height(PickerItemHeight)
            .clickable(interactionSource = null, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = if (textAlign == TextAlign.End) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = item.toString(),
            modifier = Modifier
                .graphicsLayer {
                    transformOrigin = if (textAlign == TextAlign.End) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
                    scaleX = scale
                    scaleY = scale
                }
                .alpha(easedClosenessToSelection),
            color = color,
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

@Composable
private fun description(value: TimeSignature): String {
    val resource: PluralStringResource = when (value.noteValue) {
        1 -> Res.plurals.time_signature_description_whole
        2 -> Res.plurals.time_signature_description_half
        8 -> Res.plurals.time_signature_description_eighth
        16 -> Res.plurals.time_signature_description_sixteenth
        32 -> Res.plurals.time_signature_description_thirty_second
        else -> Res.plurals.time_signature_description_quarter
    }
    return pluralStringResource(resource, value.noteCount, value.noteCount)
}

private const val PRESETS_PER_ROW = 4
private val Presets = listOf(
    TimeSignature(2, 4),
    TimeSignature(3, 4),
    TimeSignature(4, 4),
    TimeSignature(5, 4),
    TimeSignature(6, 8),
    TimeSignature(7, 8),
    TimeSignature(9, 8),
    TimeSignature(12, 8),
)
private val NoteCounts = (1..32).toList()
private val NoteValues = listOf(1, 2, 4, 8, 16, 32)
private val PickerItemHeight = 48.dp
private val PickerHeight = PickerItemHeight * 3
private val CompactHeightThreshold = 480.dp

@Preview
@Composable
fun TimeSignatureEditDialogPreview() = ClickTrackTheme {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        TimeSignatureEditDialogContent(
            initialValue = TimeSignature(6, 8),
            onConfirm = {},
            onCancel = {},
        )
    }
}
