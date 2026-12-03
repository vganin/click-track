package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

@Composable
fun NumberInputField(
    state: MutableState<Int>,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    showSign: Boolean = false,
    allowedNumbersRange: IntRange = DEFAULT_ALLOWED_NUMBERS_RANGE,
    fallbackNumber: Int? = null,
    suffix: String? = null,
) {
    NumberInputField(
        value = state.value,
        onValueChange = { state.value = it },
        modifier = modifier,
        isError = isError,
        showSign = showSign,
        allowedNumbersRange = allowedNumbersRange,
        fallbackNumber = fallbackNumber,
        suffix = suffix,
    )
}

@Composable
fun NumberInputField(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    showSign: Boolean = false,
    allowedNumbersRange: IntRange = DEFAULT_ALLOWED_NUMBERS_RANGE,
    fallbackNumber: Int? = null,
    suffix: String? = null,
) {
    val valueCoerced = value.coerceIn(allowedNumbersRange)
    val currentValue by rememberUpdatedState(valueCoerced)
    val currentOnValueChange by rememberUpdatedState(onValueChange)

    val textFieldState = rememberTextFieldState(valueCoerced.toText(showSign))

    LaunchedEffect(valueCoerced, showSign) {
        val text = valueCoerced.toText(showSign)
        if (textFieldState.text.toString() != text) {
            textFieldState.setTextAndPlaceCursorAtEnd(text)
        }
    }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { text ->
            val newInt = text.toIntOrNull() ?: return@collect
            if (newInt != currentValue) {
                currentOnValueChange(newInt)
            }
        }
    }

    val inputTransformation = remember(showSign, allowedNumbersRange) {
        InputTransformation {
            val newText = asCharSequence().toString()
            if (isIntermediateEditText(newText, showSign)) return@InputTransformation

            val newInt = newText.toIntOrNull()
            if (newInt == null || newInt !in allowedNumbersRange) {
                revertAllChanges()
                return@InputTransformation
            }

            val normalizedText = newInt.toText(showSign)
            if (normalizedText != newText) {
                replace(0, length, normalizedText)
                placeCursorAtEnd()
            }
        }
    }

    val outputTransformation = remember(suffix) {
        suffix?.let { OutputTransformation { append(it) } }
    }

    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    BasicTextField(
        state = textFieldState,
        modifier = modifier
            .focusableBorder(isError = isError)
            .onFocusChanged {
                if (isFocused == it.isFocused) {
                    return@onFocusChanged
                }

                isFocused = it.isFocused

                if (isFocused) {
                    coroutineScope.launch {
                        textFieldState.edit { selectAll() }
                    }
                } else if (isIntermediateEditText(textFieldState.text.toString(), showSign)) {
                    if (fallbackNumber != null && fallbackNumber != valueCoerced) {
                        onValueChange(fallbackNumber)
                    }
                    textFieldState.setTextAndPlaceCursorAtEnd(valueCoerced.toText(showSign))
                }
            }
            .padding(8.dp),
        inputTransformation = inputTransformation,
        textStyle = LocalTextStyle.current
            .copy(
                color = LocalContentColor.current,
                textAlign = TextAlign.Center,
            ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        onKeyboardAction = { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(LocalContentColor.current),
        outputTransformation = outputTransformation,
    )
}

private fun isIntermediateEditText(text: String, showSign: Boolean): Boolean {
    return text in if (showSign) {
        listOf("-", "+", "")
    } else {
        listOf("")
    }
}

private fun Int.toText(showSign: Boolean): String {
    return if (showSign) {
        if (this < 0) {
            "-${this.absoluteValue}"
        } else {
            "+$this"
        }
    } else {
        this.toString()
    }
}

private val DEFAULT_ALLOWED_NUMBERS_RANGE = 0..999999

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    Column {
        NumberInputField(state = remember { mutableStateOf(666) })
        NumberInputField(state = remember { mutableStateOf(1666) }, allowedNumbersRange = -999..999)
    }
}
