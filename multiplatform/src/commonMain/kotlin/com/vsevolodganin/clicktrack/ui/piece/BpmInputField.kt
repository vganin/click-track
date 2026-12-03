package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.bpm_input_suffix
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import org.jetbrains.compose.resources.stringResource

@Composable
fun BpmInputField(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    showSign: Boolean = false,
    allowedNumbersRange: IntRange = BeatsPerMinute.VALID_TEMPO_RANGE,
    fallbackNumber: Int? = 1,
) {
    NumberInputField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        isError = isError,
        showSign = showSign,
        allowedNumbersRange = allowedNumbersRange,
        fallbackNumber = fallbackNumber,
        suffix = stringResource(Res.string.bpm_input_suffix),
    )
}
