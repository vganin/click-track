package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_type_number
import org.jetbrains.compose.resources.stringResource

@Composable
fun Stepper(
    value: String,
    onValueSet: (Int) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
    format: NumberInputFormat = NumberInputFormat.COUNT,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    minValueWidth: Dp = 56.dp,
    valueStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    NumberControl(
        text = value,
        onNumberSet = onValueSet,
        onDecrease = onDecrease,
        onIncrease = onIncrease,
        decreaseDescription = decreaseDescription,
        increaseDescription = increaseDescription,
        editDescription = stringResource(Res.string.general_type_number),
        editorState = editorState,
        textStyle = valueStyle,
        modifier = modifier,
        format = format,
        canDecrease = canDecrease,
        canIncrease = canIncrease,
        minNumberWidth = minValueWidth,
    )
}
