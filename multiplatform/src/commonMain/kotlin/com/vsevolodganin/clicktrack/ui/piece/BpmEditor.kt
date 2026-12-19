package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_done
import clicktrack.multiplatform.generated.resources.metronome_bpm_edit
import com.vsevolodganin.clicktrack.metronome.bpmFromInput
import com.vsevolodganin.clicktrack.metronome.sanitizeBpmInput
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.stringResource

class BpmEditorState {
    internal var bounds: Rect? by mutableStateOf(null)
    internal val actionBounds = mutableMapOf<BpmEditAction, Rect>()
    internal var isCancelled = false

    val isEditing: Boolean get() = bounds != null

    internal fun contains(position: Offset): Boolean {
        return bounds?.contains(position) == true || actionBounds.values.any { it.contains(position) }
    }
}

enum class BpmEditAction {
    CANCEL,
    CONFIRM,
}

@Composable
fun rememberBpmEditorState(): BpmEditorState = remember { BpmEditorState() }

@Composable
fun BpmEditorState.animateMorphProgress(): Float {
    val progress by animateFloatAsState(
        targetValue = if (isEditing) 1f else 0f,
        animationSpec = tween(BPM_BUTTON_MORPH_MILLIS),
    )
    return progress
}

fun Modifier.finishBpmEditingOnOutsideTouch(bpmEditorState: BpmEditorState): Modifier = composed {
    val focusManager = LocalFocusManager.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    onGloballyPositioned { coordinates = it }
        .pointerInput(bpmEditorState) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (!bpmEditorState.isEditing) return@awaitEachGesture
                val position = coordinates?.localToWindow(down.position) ?: return@awaitEachGesture
                if (!bpmEditorState.contains(position)) {
                    focusManager.clearFocus()
                }
            }
        }
}

@Composable
fun BpmEditButton(
    action: BpmEditAction,
    bpmEditorState: BpmEditorState,
    morphProgress: Float,
    onStep: () -> Unit,
    canStep: Boolean,
    stepDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val focusManager = LocalFocusManager.current
    val isEditing = bpmEditorState.isEditing
    val colors = MaterialTheme.colorScheme
    val glyph: MorphingGlyph
    val editActionDescription: String
    val editActionContainerColor: Color
    val editActionContentColor: Color
    val onEditAction: () -> Unit
    when (action) {
        BpmEditAction.CANCEL -> {
            glyph = MorphingGlyph.MINUS_TO_CROSS
            editActionDescription = stringResource(Res.string.general_cancel)
            editActionContainerColor = colors.surfaceContainerHighest
            editActionContentColor = colors.onSurface
            onEditAction = {
                bpmEditorState.isCancelled = true
                focusManager.clearFocus()
            }
        }
        BpmEditAction.CONFIRM -> {
            glyph = MorphingGlyph.PLUS_TO_CHECK
            editActionDescription = stringResource(Res.string.general_done)
            editActionContainerColor = colors.primary
            editActionContentColor = colors.onPrimary
            onEditAction = { focusManager.clearFocus() }
        }
    }

    RepeatingIconButton(
        onClick = if (isEditing) onEditAction else onStep,
        enabled = isEditing || canStep,
        repeats = !isEditing,
        containerColor = lerp(colors.surfaceContainerHighest, editActionContainerColor, morphProgress),
        contentColor = lerp(colors.onSurface, editActionContentColor, morphProgress),
        size = size,
        modifier = modifier.onGloballyPositioned { bpmEditorState.actionBounds[action] = it.boundsInWindow() },
    ) {
        MorphingGlyphIcon(
            glyph = glyph,
            progress = morphProgress,
            contentDescription = if (isEditing) editActionDescription else stepDescription,
        )
    }
}

@Composable
fun BpmNumber(
    bpm: BeatsPerMinute,
    onBpmSet: (BeatsPerMinute) -> Unit,
    bpmEditorState: BpmEditorState,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digitsWidth = remember(textMeasurer, textStyle, density) {
        with(density) { textMeasurer.measure(BPM_NUMBER_WIDTH_SAMPLE, textStyle).size.width.toDp() }
    }
    val numberModifier = modifier
        .width(digitsWidth + BPM_NUMBER_HORIZONTAL_PADDING * 2)
        .clip(MaterialTheme.shapes.large)

    if (isEditing) {
        BpmNumberEditor(
            bpm = bpm,
            textStyle = textStyle,
            onFinish = { newBpm ->
                isEditing = false
                newBpm?.let(onBpmSet)
            },
            bpmEditorState = bpmEditorState,
            modifier = numberModifier,
        )
    } else {
        Text(
            text = bpm.value.toString(),
            style = textStyle,
            modifier = numberModifier.clickable(onClickLabel = stringResource(Res.string.metronome_bpm_edit)) { isEditing = true },
        )
    }
}

@Composable
private fun BpmNumberEditor(
    bpm: BeatsPerMinute,
    textStyle: TextStyle,
    onFinish: (BeatsPerMinute?) -> Unit,
    bpmEditorState: BpmEditorState,
    modifier: Modifier = Modifier,
) {
    val initialText = bpm.value.toString()
    val textFieldState = rememberTextFieldState(initialText, initialSelection = TextRange(0, initialText.length))
    var hasBeenFocused by remember { mutableStateOf(false) }
    val currentOnFinish by rememberUpdatedState(onFinish)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        bpmEditorState.isCancelled = false
        focusRequester.requestFocus()
    }

    DisposableEffect(Unit) {
        onDispose { bpmEditorState.bounds = null }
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
            .onGloballyPositioned { bpmEditorState.bounds = it.boundsInWindow() }
            .onFocusChanged { focusState ->
                when {
                    focusState.isFocused -> hasBeenFocused = true
                    hasBeenFocused -> currentOnFinish(
                        if (bpmEditorState.isCancelled) null else bpmFromInput(textFieldState.text.toString()),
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

@Composable
fun RepeatingIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    repeats: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 56.dp,
    content: @Composable () -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentRepeats by rememberUpdatedState(repeats)
    val interactionSource = remember { MutableInteractionSource() }
    var hasRepeated by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            if (interaction !is PressInteraction.Press) return@collectLatest
            hasRepeated = false
            if (!currentRepeats) return@collectLatest
            delay(REPEAT_INITIAL_DELAY)
            while (currentEnabled && currentRepeats) {
                hasRepeated = true
                currentOnClick()
                delay(REPEAT_INTERVAL)
            }
        }
    }

    FilledTonalIconButton(
        onClick = { if (hasRepeated) hasRepeated = false else currentOnClick() },
        enabled = enabled,
        interactionSource = interactionSource,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        modifier = modifier.size(size),
        content = content,
    )
}

private const val BPM_NUMBER_WIDTH_SAMPLE = "000"
private const val BPM_BUTTON_MORPH_MILLIS = 250
private val BPM_NUMBER_HORIZONTAL_PADDING = 8.dp
private val REPEAT_INITIAL_DELAY = 400.milliseconds
private val REPEAT_INTERVAL = 60.milliseconds
