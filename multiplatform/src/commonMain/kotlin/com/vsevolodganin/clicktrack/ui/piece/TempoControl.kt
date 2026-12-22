package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_done
import clicktrack.multiplatform.generated.resources.metronome_bpm_edit
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import com.vsevolodganin.clicktrack.metronome.bpmFromInput
import com.vsevolodganin.clicktrack.metronome.sanitizeBpmInput
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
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
    editorState: TempoEditorState,
    modifier: Modifier = Modifier,
    size: TempoControlSize = TempoControlSize.LARGE,
    step: Int = 1,
    range: IntRange = BeatsPerMinute.VALID_TEMPO_RANGE,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(size.spacing),
    ) {
        val focusManager = LocalFocusManager.current
        val isEditing = editorState.isEditing
        val morphProgress by animateFloatAsState(
            targetValue = if (isEditing) 1f else 0f,
            animationSpec = tween(BPM_BUTTON_MORPH_MILLIS),
        )

        TempoButton(
            glyph = MorphingGlyph.MINUS_TO_CROSS,
            morphProgress = morphProgress,
            isEditing = isEditing,
            buttonSize = size.buttonSize,
            onStep = { onBpmChange(BeatsPerMinuteOffset((bpm.value - step).coerceIn(range) - bpm.value)) },
            canStep = bpm.value > range.first,
            onEditAction = {
                editorState.isCancelled = true
                focusManager.clearFocus()
            },
            stepDescription = stringResource(Res.string.metronome_decrease_bpm),
            editActionDescription = stringResource(Res.string.general_cancel),
            editActionContainerColor = MaterialTheme.colorScheme.controlContainer,
            editActionContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.onGloballyPositioned { editorState.actionBounds[TempoEditAction.CANCEL] = it.boundsInWindow() },
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BpmNumber(
                bpm = bpm,
                onBpmSet = { onBpmSet(it.value.coerceIn(range).bpm) },
                textStyle = when (size) {
                    TempoControlSize.LARGE -> MaterialTheme.typography.displayLarge
                    TempoControlSize.MEDIUM -> MaterialTheme.typography.headlineSmall
                    TempoControlSize.SMALL -> MaterialTheme.typography.titleLarge
                },
                editorState = editorState,
            )
            val label = when (size) {
                TempoControlSize.LARGE -> "${stringResource(Res.string.metronome_bpm_label)} · ${bpm.tempoMarking.displayName}"
                TempoControlSize.MEDIUM -> stringResource(Res.string.metronome_bpm_label)
                TempoControlSize.SMALL -> null
            }
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TempoButton(
            glyph = MorphingGlyph.PLUS_TO_CHECK,
            morphProgress = morphProgress,
            isEditing = isEditing,
            buttonSize = size.buttonSize,
            onStep = { onBpmChange(BeatsPerMinuteOffset((bpm.value + step).coerceIn(range) - bpm.value)) },
            canStep = bpm.value < range.last,
            onEditAction = { focusManager.clearFocus() },
            stepDescription = stringResource(Res.string.metronome_increase_bpm),
            editActionDescription = stringResource(Res.string.general_done),
            editActionContainerColor = MaterialTheme.colorScheme.primary,
            editActionContentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.onGloballyPositioned { editorState.actionBounds[TempoEditAction.CONFIRM] = it.boundsInWindow() },
        )
    }
}

@Composable
private fun TempoButton(
    glyph: MorphingGlyph,
    morphProgress: Float,
    isEditing: Boolean,
    buttonSize: Dp,
    onStep: () -> Unit,
    canStep: Boolean,
    onEditAction: () -> Unit,
    stepDescription: String,
    editActionDescription: String,
    editActionContainerColor: Color,
    editActionContentColor: Color,
    modifier: Modifier = Modifier,
) {
    RepeatingIconButton(
        onClick = if (isEditing) onEditAction else onStep,
        enabled = isEditing || canStep,
        repeats = !isEditing,
        containerColor = lerp(MaterialTheme.colorScheme.controlContainer, editActionContainerColor, morphProgress),
        contentColor = lerp(MaterialTheme.colorScheme.onSurface, editActionContentColor, morphProgress),
        size = buttonSize,
        modifier = modifier,
    ) {
        MorphingGlyphIcon(
            glyph = glyph,
            progress = morphProgress,
            contentDescription = if (isEditing) editActionDescription else stepDescription,
        )
    }
}

@Composable
private fun BpmNumber(
    bpm: BeatsPerMinute,
    onBpmSet: (BeatsPerMinute) -> Unit,
    textStyle: TextStyle,
    editorState: TempoEditorState,
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val numberStyle = textStyle.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        textAlign = TextAlign.Center,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digitsWidth = remember(textMeasurer, numberStyle, density) {
        with(density) { textMeasurer.measure(BPM_NUMBER_WIDTH_SAMPLE, numberStyle).size.width.toDp() }
    }
    val modifier = Modifier
        .width(digitsWidth + BPM_NUMBER_HORIZONTAL_PADDING * 2)
        .clip(MaterialTheme.shapes.large)

    if (isEditing) {
        BpmNumberEditor(
            bpm = bpm,
            textStyle = numberStyle,
            onFinish = { newBpm ->
                isEditing = false
                newBpm?.let(onBpmSet)
            },
            editorState = editorState,
            modifier = modifier,
        )
    } else {
        Text(
            text = bpm.value.toString(),
            style = numberStyle,
            modifier = modifier.clickable(onClickLabel = stringResource(Res.string.metronome_bpm_edit)) { isEditing = true },
        )
    }
}

@Composable
private fun BpmNumberEditor(
    bpm: BeatsPerMinute,
    textStyle: TextStyle,
    onFinish: (BeatsPerMinute?) -> Unit,
    editorState: TempoEditorState,
    modifier: Modifier = Modifier,
) {
    val initialText = bpm.value.toString()
    val textFieldState = rememberTextFieldState(initialText, initialSelection = TextRange(0, initialText.length))
    var hasBeenFocused by remember { mutableStateOf(false) }
    val currentOnFinish by rememberUpdatedState(onFinish)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        editorState.isCancelled = false
        focusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        onDispose { editorState.bounds = null }
    }

    BasicTextField(
        state = textFieldState,
        inputTransformation = BpmInputTransformation,
        textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { focusManager.clearFocus() },
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .focusRequester(focusRequester)
            .onGloballyPositioned { editorState.bounds = it.boundsInWindow() }
            .onFocusChanged { focusState ->
                when {
                    focusState.isFocused -> hasBeenFocused = true
                    hasBeenFocused -> currentOnFinish(
                        if (editorState.isCancelled) null else bpmFromInput(textFieldState.text.toString()),
                    )
                }
            },
    )
}

private val BpmInputTransformation = InputTransformation {
    val current = asCharSequence().toString()
    val sanitized = sanitizeBpmInput(current)
    if (sanitized != current) replace(0, length, sanitized)
}

internal enum class TempoEditAction {
    CANCEL,
    CONFIRM,
}

class TempoEditorState {
    internal var bounds: Rect? by mutableStateOf(null)
    internal val actionBounds = mutableMapOf<TempoEditAction, Rect>()
    internal var isCancelled = false

    val isEditing: Boolean get() = bounds != null

    internal fun contains(position: Offset): Boolean {
        return bounds?.contains(position) == true || actionBounds.values.any { it.contains(position) }
    }
}

fun Modifier.finishTempoEditingOnOutsideTouch(editorState: TempoEditorState): Modifier = composed {
    val focusManager = LocalFocusManager.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    onGloballyPositioned { coordinates = it }
        .pointerInput(editorState) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!editorState.isEditing) return@awaitEachGesture
                val position = coordinates?.localToWindow(down.position) ?: return@awaitEachGesture
                if (!editorState.contains(position)) {
                    focusManager.clearFocus()
                }
            }
        }
}

private const val BPM_NUMBER_WIDTH_SAMPLE = "000"
private const val BPM_BUTTON_MORPH_MILLIS = 250
private val BPM_NUMBER_HORIZONTAL_PADDING = 8.dp

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    Column {
        for (size in TempoControlSize.entries) {
            TempoControl(
                bpm = 90.bpm,
                onBpmChange = {},
                onBpmSet = {},
                editorState = remember { TempoEditorState() },
                size = size,
            )
        }
    }
}
