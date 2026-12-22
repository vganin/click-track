package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_change_sign
import clicktrack.multiplatform.generated.resources.general_done
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NumberControl(
    text: String,
    onNumberSet: (Int) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    editDescription: String,
    editorState: NumberEditorState,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    format: NumberInputFormat = NumberInputFormat.COUNT,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    buttonSize: Dp = 44.dp,
    spacing: Dp = 4.dp,
    minNumberWidth: Dp = 0.dp,
    numberPadding: Dp = 0.dp,
    label: String? = null,
    isNumberOnTop: Boolean = false,
) {
    val focusManager = LocalFocusManager.current
    val isEditing = editorState.isEditing
    val morphProgress by animateFloatAsState(
        targetValue = if (isEditing) 1f else 0f,
        animationSpec = tween(BUTTON_MORPH_MILLIS),
    )

    val decreaseControls = @Composable {
        EditableStepButton(
            glyph = MorphingGlyph.MINUS_TO_CROSS,
            morphProgress = morphProgress,
            isEditing = isEditing,
            buttonSize = buttonSize,
            onStep = onDecrease,
            canStep = canDecrease,
            onEditAction = {
                editorState.isCancelled = true
                focusManager.clearFocus()
            },
            stepDescription = decreaseDescription,
            editActionDescription = stringResource(Res.string.general_cancel),
            editActionContainerColor = MaterialTheme.colorScheme.controlContainer,
            editActionContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.onGloballyPositioned { editorState.actionBounds[NumberEditAction.CANCEL] = it.boundsInWindow() },
        )

        if (isEditing && format == NumberInputFormat.SIGNED) {
            FlipSignButton(
                onClick = editorState::flipSign,
                modifier = Modifier.onGloballyPositioned { editorState.actionBounds[NumberEditAction.FLIP_SIGN] = it.boundsInWindow() },
            )
        }
    }
    val number = @Composable { numberModifier: Modifier ->
        Column(modifier = numberModifier, horizontalAlignment = Alignment.CenterHorizontally) {
            EditableNumber(
                text = text,
                onNumberSet = onNumberSet,
                format = format,
                textStyle = textStyle,
                minWidth = minNumberWidth,
                horizontalPadding = numberPadding,
                editDescription = editDescription,
                editorState = editorState,
            )
            if (label != null) {
                Text(
                    text = label,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
    val increaseControls = @Composable {
        EditableStepButton(
            glyph = MorphingGlyph.PLUS_TO_CHECK,
            morphProgress = morphProgress,
            isEditing = isEditing,
            buttonSize = buttonSize,
            onStep = onIncrease,
            canStep = canIncrease,
            onEditAction = { focusManager.clearFocus() },
            stepDescription = increaseDescription,
            editActionDescription = stringResource(Res.string.general_done),
            editActionContainerColor = MaterialTheme.colorScheme.primary,
            editActionContentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.onGloballyPositioned { editorState.actionBounds[NumberEditAction.CONFIRM] = it.boundsInWindow() },
        )
    }

    if (isNumberOnTop) {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            number(Modifier)
            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                decreaseControls()
                increaseControls()
            }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            decreaseControls()
            number(Modifier.weight(1f, fill = false))
            increaseControls()
        }
    }
}

@Composable
private fun EditableStepButton(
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
private fun EditableNumber(
    text: String,
    onNumberSet: (Int) -> Unit,
    format: NumberInputFormat,
    textStyle: TextStyle,
    minWidth: Dp,
    horizontalPadding: Dp,
    editDescription: String,
    editorState: NumberEditorState,
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val numberStyle = textStyle.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        textAlign = TextAlign.Center,
    )
    val shownText = if (isEditing) editorState.textFieldState?.text?.toString() ?: text else text
    val width = maxOf(textWidth(format.widthSample, numberStyle), textWidth(shownText, numberStyle))
    val modifier = Modifier
        .shrinkToFit()
        .width(maxOf(minWidth, width + maxOf(horizontalPadding, MIN_NUMBER_PADDING) * 2))

    if (isEditing) {
        NumberEditor(
            initialText = format.sanitize(text, previousText = text),
            format = format,
            textStyle = numberStyle,
            onFinish = { number ->
                isEditing = false
                number?.let(onNumberSet)
            },
            editorState = editorState,
            modifier = modifier,
        )
    } else {
        Text(
            text = text,
            style = numberStyle,
            maxLines = 1,
            modifier = modifier
                .underline(width = textWidth(text, numberStyle), thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = editDescription) { isEditing = true },
        )
    }
}

@Composable
private fun NumberEditor(
    initialText: String,
    format: NumberInputFormat,
    textStyle: TextStyle,
    onFinish: (Int?) -> Unit,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    val textFieldState = rememberTextFieldState(initialText, initialSelection = TextRange(0, initialText.length))
    var hasBeenFocused by remember { mutableStateOf(false) }
    val currentOnFinish by rememberUpdatedState(onFinish)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        editorState.isCancelled = false
        focusRequester.requestFocus()
    }

    DisposableEffect(textFieldState) {
        editorState.textFieldState = textFieldState
        onDispose {
            editorState.bounds = null
            editorState.textFieldState = null
        }
    }

    val underlineWidth = maxOf(textWidth(format.widthSample, textStyle), textWidth(textFieldState.text.toString(), textStyle))

    BasicTextField(
        state = textFieldState,
        inputTransformation = remember(format) { NumberInputTransformation(format) },
        textStyle = textStyle.copy(color = textStyle.color.takeOrElse { MaterialTheme.colorScheme.onSurface }),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { focusManager.clearFocus() },
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = modifier
            .underline(width = underlineWidth, thickness = 2.dp, color = MaterialTheme.colorScheme.primary)
            .focusRequester(focusRequester)
            .onGloballyPositioned { editorState.bounds = it.boundsInWindow() }
            .onFocusChanged { focusState ->
                when {
                    focusState.isFocused -> hasBeenFocused = true
                    hasBeenFocused -> {
                        val text = textFieldState.text.toString()
                        currentOnFinish(if (editorState.isCancelled || text == initialText) null else format.parse(text))
                    }
                }
            },
    )
}

@Composable
private fun textWidth(text: String, style: TextStyle): Dp {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(textMeasurer, density, text, style) {
        with(density) { textMeasurer.measure(text, style).size.width.toDp() }
    }
}

private fun Modifier.shrinkToFit(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val scale = if (placeable.width > constraints.maxWidth) constraints.maxWidth / placeable.width.toFloat() else 1f
    layout(width = (placeable.width * scale).roundToInt(), height = (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(IntOffset.Zero) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

private fun Modifier.underline(width: Dp, thickness: Dp, color: Color): Modifier = drawBehind {
    val lineWidth = width.toPx().coerceAtMost(size.width)
    drawRect(
        color = color,
        topLeft = Offset((size.width - lineWidth) / 2, size.height - thickness.toPx()),
        size = Size(lineWidth, thickness.toPx()),
    )
}

private class NumberInputTransformation(private val format: NumberInputFormat) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val current = asCharSequence().toString()
        val sanitized = format.sanitize(current, previousText = originalText.toString())
        if (sanitized != current) {
            replace(0, length, sanitized)
            placeCursorAtEnd()
        }
    }
}

@Composable
private fun FlipSignButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.general_change_sign)

    Surface(
        onClick = onClick,
        modifier = modifier
            .size(width = 36.dp, height = 44.dp)
            .semantics { contentDescription = description },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.controlContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = "±", modifier = Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleLarge)
        }
    }
}

internal enum class NumberEditAction {
    CANCEL,
    CONFIRM,
    FLIP_SIGN,
}

class NumberEditorState {
    internal var bounds: Rect? by mutableStateOf(null)
    internal var textFieldState: TextFieldState? by mutableStateOf(null)
    internal val actionBounds = mutableMapOf<NumberEditAction, Rect>()
    internal var isCancelled = false

    val isEditing: Boolean get() = bounds != null

    internal fun flipSign() {
        textFieldState?.edit {
            val isAllSelected = selection.length == length
            replace(0, length, withFlippedSign(asCharSequence().toString()))
            if (isAllSelected) selectAll() else placeCursorAtEnd()
        }
    }

    internal fun contains(position: Offset): Boolean {
        return bounds?.contains(position) == true || actionBounds.values.any { it.contains(position) }
    }
}

fun Modifier.finishNumberEditingOnOutsideTouch(vararg editorStates: NumberEditorState): Modifier = composed {
    val focusManager = LocalFocusManager.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    onGloballyPositioned { coordinates = it }
        .pointerInput(*editorStates) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val editorState = editorStates.firstOrNull { it.isEditing } ?: return@awaitEachGesture
                val position = coordinates?.localToWindow(down.position) ?: return@awaitEachGesture
                if (!editorState.contains(position)) {
                    focusManager.clearFocus()
                }
            }
        }
}

fun Modifier.keepInViewWhileEditing(editorState: NumberEditorState, scrollState: ScrollState): Modifier = composed {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val margin = with(LocalDensity.current) { EDITED_ROW_MARGIN.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(editorState.isEditing, scrollState.viewportSize, size) {
        if (editorState.isEditing) {
            bringIntoViewRequester.bringIntoView(size.toSize().toRect().inflate(margin))
        }
    }

    bringIntoViewRequester(bringIntoViewRequester).onSizeChanged { size = it }
}

private val EDITED_ROW_MARGIN = 12.dp
private const val BUTTON_MORPH_MILLIS = 250
private val MIN_NUMBER_PADDING = 3.dp
