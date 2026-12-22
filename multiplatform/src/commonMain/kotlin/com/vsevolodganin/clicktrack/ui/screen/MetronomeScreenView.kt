package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_done
import clicktrack.multiplatform.generated.resources.metronome_accent_hint
import clicktrack.multiplatform.generated.resources.metronome_bpm_edit
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_bpm_meter_tap
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import clicktrack.multiplatform.generated.resources.metronome_reset
import clicktrack.multiplatform.generated.resources.metronome_screen_title
import clicktrack.multiplatform.generated.resources.metronome_subdivision
import clicktrack.multiplatform.generated.resources.metronome_tempo_wheel
import clicktrack.multiplatform.generated.resources.metronome_time_signature
import com.vsevolodganin.clicktrack.metronome.BPM_METER_MIN_TAP_COUNT
import com.vsevolodganin.clicktrack.metronome.BPM_METER_TIME_WINDOW_MILLIS
import com.vsevolodganin.clicktrack.metronome.MetronomeState
import com.vsevolodganin.clicktrack.metronome.MetronomeViewModel
import com.vsevolodganin.clicktrack.metronome.bpmFromInput
import com.vsevolodganin.clicktrack.metronome.sanitizeBpmInput
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.piece.BeatIndicator
import com.vsevolodganin.clicktrack.ui.piece.BpmWheel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.MorphingGlyph
import com.vsevolodganin.clicktrack.ui.piece.MorphingGlyphIcon
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.SubdivisionsChooser
import com.vsevolodganin.clicktrack.ui.piece.TimeSignatureEditDialog
import com.vsevolodganin.clicktrack.ui.piece.subdivisionIcon
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreenView(viewModel: MetronomeViewModel, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val canReset = viewModel.state.collectAsState().value?.canReset == true

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(text = stringResource(Res.string.metronome_screen_title)) },
                actions = {
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.onReset()
                        },
                        enabled = canReset,
                    ) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = stringResource(Res.string.metronome_reset))
                    }
                },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            state = viewModel.state.collectAsState().value ?: return@Scaffold,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Content(
    viewModel: MetronomeViewModel,
    state: MetronomeState,
    modifier: Modifier = Modifier,
) {
    val bpmEditorState = remember { BpmEditorState() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .finishBpmEditingOnOutsideTouch(bpmEditorState),
    ) {
        if (maxWidth > maxHeight) {
            LandscapeContent(viewModel = viewModel, state = state, bpmEditorState = bpmEditorState)
        } else {
            PortraitContent(viewModel = viewModel, state = state, bpmEditorState = bpmEditorState)
        }
    }

    val bottomSheetState = bottomSheetState(viewModel)
    // FIXME: Checking both states to give animation an opportunity to finish
    if (state.areOptionsExpanded || bottomSheetState.isVisible) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.onOptionsExpandedChange(false) },
            sheetState = bottomSheetState,
        ) {
            Options(viewModel)
        }
    }
}

@Composable
private fun PortraitContent(viewModel: MetronomeViewModel, state: MetronomeState, bpmEditorState: BpmEditorState) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scrollState = rememberScrollState()

        PortraitLayout(
            beats = {
                MetronomeBeatIndicator(
                    viewModel = viewModel,
                    state = state,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            hint = {
                AccentHint(
                    isVisible = state.isAccentHintVisible,
                    modifier = Modifier.padding(top = 12.dp),
                )
            },
            tempo = {
                TempoControl(
                    bpm = state.bpm,
                    onBpmChange = viewModel::onBpmChange,
                    onBpmSet = viewModel::onBpmSet,
                    bpmEditorState = bpmEditorState,
                )
            },
            meter = {
                MeterSettings(
                    state = state,
                    onTimeSignatureChange = viewModel::onTimeSignatureChange,
                    onSubdivisionClick = viewModel::onToggleOptions,
                )
            },
            playback = {
                PlaybackControls(
                    state = state,
                    viewModel = viewModel,
                )
            },
            modifier = Modifier
                .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                .heightIn(min = maxHeight)
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun PortraitLayout(
    beats: @Composable () -> Unit,
    hint: @Composable () -> Unit,
    tempo: @Composable () -> Unit,
    meter: @Composable () -> Unit,
    playback: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(beats, hint, tempo, meter, playback),
        modifier = modifier.fillMaxWidth(),
    ) { (beatsMeasurables, hintMeasurables, tempoMeasurables, meterMeasurables, playbackMeasurables), constraints ->
        val width = constraints.maxWidth
        val contentConstraints = Constraints(maxWidth = width)
        val hintPlaceable = hintMeasurables.firstOrNull()?.measure(contentConstraints)
        val tempoPlaceable = tempoMeasurables.first().measure(contentConstraints)
        val meterPlaceable = meterMeasurables.first().measure(contentConstraints)

        val hintHeight = hintPlaceable?.height ?: 0
        val minGap = PORTRAIT_MIN_GAP.roundToPx()
        val tempoGap = PORTRAIT_TEMPO_GAP.roundToPx()
        val fixedHeight = hintHeight + tempoPlaceable.height + tempoGap + meterPlaceable.height + minGap * 2
        val maxBeatsHeight = PORTRAIT_MAX_BEATS_HEIGHT.roundToPx()
        val minBeatsHeight = PORTRAIT_MIN_BEATS_HEIGHT.roundToPx()
        val maxPlaybackHeight = MAX_WHEEL_SIZE.roundToPx()
        val minPlaybackHeight = MIN_WHEEL_SIZE.roundToPx()

        val lacking = (fixedHeight + maxBeatsHeight + maxPlaybackHeight - constraints.minHeight).coerceAtLeast(0)
        val beatsHeight = (maxBeatsHeight - lacking / 2).coerceAtLeast(minBeatsHeight)
        val playbackHeight = (maxPlaybackHeight - (lacking - (maxBeatsHeight - beatsHeight))).coerceAtLeast(minPlaybackHeight)

        val beatsPlaceable = beatsMeasurables.first().measure(Constraints.fixed(width, beatsHeight))
        val playbackPlaceable = playbackMeasurables.first().measure(Constraints(maxWidth = width, maxHeight = playbackHeight))

        val height = maxOf(constraints.minHeight, fixedHeight + beatsHeight + playbackHeight)
        val free = height - beatsHeight - tempoPlaceable.height - tempoGap - meterPlaceable.height - playbackPlaceable.height
        val tempoY = beatsHeight + maxOf(free / 2, hintHeight + minGap)

        layout(width, height) {
            beatsPlaceable.place(0, 0)
            hintPlaceable?.place((width - hintPlaceable.width) / 2, beatsHeight)
            tempoPlaceable.place((width - tempoPlaceable.width) / 2, tempoY)
            meterPlaceable.place(0, tempoY + tempoPlaceable.height + tempoGap)
            playbackPlaceable.place(0, height - playbackPlaceable.height)
        }
    }
}

@Composable
private fun LandscapeContent(viewModel: MetronomeViewModel, state: MetronomeState, bpmEditorState: BpmEditorState) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    MetronomeBeatIndicator(
                        viewModel = viewModel,
                        state = state,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp),
                    )
                    AccentHint(
                        isVisible = state.isAccentHintVisible,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                TempoControl(
                    bpm = state.bpm,
                    onBpmChange = viewModel::onBpmChange,
                    onBpmSet = viewModel::onBpmSet,
                    bpmEditorState = bpmEditorState,
                )
                MeterSettings(
                    state = state,
                    onTimeSignatureChange = viewModel::onTimeSignatureChange,
                    onSubdivisionClick = viewModel::onToggleOptions,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            PlaybackControls(
                state = state,
                viewModel = viewModel,
            )
        }
    }
}

@Composable
private fun MetronomeBeatIndicator(viewModel: MetronomeViewModel, state: MetronomeState, modifier: Modifier = Modifier) {
    BeatIndicator(
        bpm = state.bpm,
        timeSignature = state.timeSignature,
        pattern = state.pattern,
        accents = state.accents,
        progress = state.progress,
        onBeatClick = viewModel::onBeatAccentToggle,
        modifier = modifier,
    )
}

@Composable
private fun AccentHint(isVisible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible = isVisible, enter = fadeIn(), exit = fadeOut() + shrinkVertically()) {
        Text(
            text = stringResource(Res.string.metronome_accent_hint),
            modifier = modifier,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TempoControl(
    bpm: BeatsPerMinute,
    onBpmChange: (BeatsPerMinuteOffset) -> Unit,
    onBpmSet: (BeatsPerMinute) -> Unit,
    bpmEditorState: BpmEditorState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val focusManager = LocalFocusManager.current
        val isEditing = bpmEditorState.isEditing
        val morphProgress by animateFloatAsState(
            targetValue = if (isEditing) 1f else 0f,
            animationSpec = tween(BPM_BUTTON_MORPH_MILLIS),
        )

        TempoButton(
            glyph = MorphingGlyph.MINUS_TO_CROSS,
            morphProgress = morphProgress,
            isEditing = isEditing,
            onStep = { onBpmChange(BeatsPerMinuteOffset(-1)) },
            canStep = bpm > BeatsPerMinute.MIN,
            onEditAction = {
                bpmEditorState.isCancelled = true
                focusManager.clearFocus()
            },
            stepDescription = stringResource(Res.string.metronome_decrease_bpm),
            editActionDescription = stringResource(Res.string.general_cancel),
            editActionContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            editActionContentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.onGloballyPositioned { bpmEditorState.actionBounds[BpmEditAction.CANCEL] = it.boundsInWindow() },
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BpmNumber(
                bpm = bpm,
                onBpmSet = onBpmSet,
                bpmEditorState = bpmEditorState,
            )
            Text(
                text = "${stringResource(Res.string.metronome_bpm_label)} · ${bpm.tempoMarking.displayName}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        TempoButton(
            glyph = MorphingGlyph.PLUS_TO_CHECK,
            morphProgress = morphProgress,
            isEditing = isEditing,
            onStep = { onBpmChange(BeatsPerMinuteOffset(1)) },
            canStep = bpm < BeatsPerMinute.MAX,
            onEditAction = { focusManager.clearFocus() },
            stepDescription = stringResource(Res.string.metronome_increase_bpm),
            editActionDescription = stringResource(Res.string.general_done),
            editActionContainerColor = MaterialTheme.colorScheme.primary,
            editActionContentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.onGloballyPositioned { bpmEditorState.actionBounds[BpmEditAction.CONFIRM] = it.boundsInWindow() },
        )
    }
}

@Composable
private fun TempoButton(
    glyph: MorphingGlyph,
    morphProgress: Float,
    isEditing: Boolean,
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
        containerColor = lerp(MaterialTheme.colorScheme.surfaceContainerHighest, editActionContainerColor, morphProgress),
        contentColor = lerp(MaterialTheme.colorScheme.onSurface, editActionContentColor, morphProgress),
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
private fun BpmNumber(bpm: BeatsPerMinute, onBpmSet: (BeatsPerMinute) -> Unit, bpmEditorState: BpmEditorState) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    val textStyle = MaterialTheme.typography.displayLarge.copy(
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum",
        textAlign = TextAlign.Center,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digitsWidth = remember(textMeasurer, textStyle, density) {
        with(density) { textMeasurer.measure(BPM_NUMBER_WIDTH_SAMPLE, textStyle).size.width.toDp() }
    }
    val modifier = Modifier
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
            modifier = modifier,
        )
    } else {
        Text(
            text = bpm.value.toString(),
            style = textStyle,
            modifier = modifier.clickable(onClickLabel = stringResource(Res.string.metronome_bpm_edit)) { isEditing = true },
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

private enum class BpmEditAction {
    CANCEL,
    CONFIRM,
}

private class BpmEditorState {
    var bounds: Rect? by mutableStateOf(null)
    val actionBounds = mutableMapOf<BpmEditAction, Rect>()
    var isCancelled = false

    val isEditing: Boolean get() = bounds != null

    fun contains(position: Offset): Boolean {
        return bounds?.contains(position) == true || actionBounds.values.any { it.contains(position) }
    }
}

private fun Modifier.finishBpmEditingOnOutsideTouch(bpmEditorState: BpmEditorState): Modifier = composed {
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
private fun RepeatingIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    repeats: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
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
        modifier = modifier.size(56.dp),
        content = content,
    )
}

@Composable
private fun MeterSettings(
    state: MetronomeState,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onSubdivisionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isTimeSignatureDialogOpened by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MeterSettingButton(
            label = stringResource(Res.string.metronome_time_signature),
            onClick = { isTimeSignatureDialogOpened = true },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Text(
                text = "${state.timeSignature.noteCount}/${state.timeSignature.noteValue}",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        MeterSettingButton(
            label = stringResource(Res.string.metronome_subdivision),
            onClick = onSubdivisionClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            val icon = subdivisionIcon(state.pattern, state.timeSignature)
            if (icon != null) {
                Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(width = 96.dp, height = 36.dp))
            } else {
                Icon(imageVector = Icons.Default.MusicNote, contentDescription = null)
            }
        }
    }

    if (isTimeSignatureDialogOpened) {
        TimeSignatureEditDialog(
            value = state.timeSignature,
            onValueChange = onTimeSignatureChange,
            onDismissRequest = { isTimeSignatureDialogOpened = false },
        )
    }
}

@Composable
private fun MeterSettingButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .heightIn(min = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun PlaybackControls(state: MetronomeState, viewModel: MetronomeViewModel, modifier: Modifier = Modifier) {
    val tempoWheelDescription = stringResource(Res.string.metronome_tempo_wheel)

    Layout(
        content = {
            Box(contentAlignment = Alignment.Center) {
                BpmWheel(
                    value = state.bpm,
                    onValueChange = viewModel::onBpmChange,
                    isTurnHintNeeded = state.isWheelHintNeeded,
                    onTurnHintShow = viewModel::onWheelHintShow,
                    modifier = Modifier
                        .size(MAX_WHEEL_SIZE)
                        .semantics { contentDescription = tempoWheelDescription },
                )
                LargeFloatingActionButton(
                    onClick = viewModel::onTogglePlay,
                    shape = CircleShape,
                ) {
                    PlayStopIcon(
                        isPlaying = state.isPlaying,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }

            TapTempoButton(onTap = viewModel::onBpmMeterClick)
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val wheel = measurables[0].measure(Constraints(maxWidth = constraints.maxHeight, maxHeight = constraints.maxHeight))
        val tap = measurables[1].measure(Constraints())

        val width = constraints.maxWidth
        val height = maxOf(wheel.height, tap.height)

        layout(width, height) {
            wheel.placeRelative(x = (width - wheel.width) / 2, y = 0)
            tap.placeRelative(
                x = (width * 3 + wheel.width - tap.width * 2) / 4,
                y = (height - tap.height) / 2,
            )
        }
    }
}

@Composable
private fun TapTempoButton(onTap: () -> Unit, modifier: Modifier = Modifier) {
    val hapticFeedback = LocalHapticFeedback.current
    var tapMarks by remember { mutableStateOf(emptyList<TimeMark>()) }

    LaunchedEffect(tapMarks) {
        val oldest = tapMarks.firstOrNull() ?: return@LaunchedEffect
        delay(TAP_WINDOW - oldest.elapsedNow())
        tapMarks = tapMarks.filter { it.elapsedNow() < TAP_WINDOW }
    }

    Surface(
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            tapMarks = tapMarks.filter { it.elapsedNow() < TAP_WINDOW } + TimeSource.Monotonic.markNow()
            onTap()
        },
        modifier = modifier.size(64.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(Res.string.metronome_bpm_meter_tap),
                maxLines = 1,
                style = LocalTextStyle.current.copy(
                    fontSize = with(LocalDensity.current) { TAP_TEXT_SIZE.toSp() },
                    lineHeight = with(LocalDensity.current) { TAP_LINE_HEIGHT.toSp() },
                    fontWeight = FontWeight.Black,
                    letterSpacing = 4.sp,
                ),
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(BPM_METER_MIN_TAP_COUNT) { index ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = if (index < tapMarks.size) 1f else 0.25f),
                            ),
                    )
                }
            }
        }
    }
}

private val PORTRAIT_MAX_BEATS_HEIGHT = 112.dp
private val PORTRAIT_MIN_BEATS_HEIGHT = 72.dp
private val PORTRAIT_MIN_GAP = 12.dp
private val PORTRAIT_TEMPO_GAP = 24.dp
private val MAX_WHEEL_SIZE = 208.dp
private val MIN_WHEEL_SIZE = 168.dp
private val TAP_TEXT_SIZE = 16.dp
private val TAP_LINE_HEIGHT = 24.dp
private const val BPM_NUMBER_WIDTH_SAMPLE = "000"
private const val BPM_BUTTON_MORPH_MILLIS = 250
private val BPM_NUMBER_HORIZONTAL_PADDING = 8.dp

private val TAP_WINDOW = BPM_METER_TIME_WINDOW_MILLIS.milliseconds

private val REPEAT_INITIAL_DELAY = 400.milliseconds
private val REPEAT_INTERVAL = 60.milliseconds

@Composable
private fun Options(viewModel: MetronomeViewModel) {
    val state = viewModel.state.collectAsState().value ?: return
    SubdivisionsChooser(
        pattern = state.pattern,
        timeSignature = state.timeSignature,
        onSubdivisionChoose = viewModel::onPatternChoose,
        modifier = Modifier.padding(8.dp).navigationBarsPadding(),
        alwaysExpanded = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun bottomSheetState(viewModel: MetronomeViewModel): SheetState {
    val externalAreOptionsExpanded = viewModel.state.collectAsState().value?.areOptionsExpanded ?: false
    val localBottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

    // Sync the external state with the local state
    LaunchedEffect(externalAreOptionsExpanded) {
        when (externalAreOptionsExpanded) {
            true -> localBottomSheetState.expand()
            false -> localBottomSheetState.hide()
        }
    }
    LaunchedEffect(localBottomSheetState.currentValue) {
        when (localBottomSheetState.currentValue) {
            SheetValue.PartiallyExpanded,
            SheetValue.Hidden,
            -> viewModel.onOptionsExpandedChange(false)
            SheetValue.Expanded -> viewModel.onOptionsExpandedChange(true)
        }
    }

    return localBottomSheetState
}

@Preview
@Composable
fun MetronomeScreenPreview(expanded: Boolean = false) = ClickTrackTheme {
    MetronomeScreenView(
        viewModel = object : MetronomeViewModel {
            override val state: StateFlow<MetronomeState?> = MutableStateFlow(
                MetronomeState(
                    bpm = 90.bpm,
                    pattern = NotePattern.QUINTUPLET_X2,
                    timeSignature = TimeSignature(4, 4),
                    progress = PlayProgress(100.milliseconds, isPaused = true),
                    isPlaying = false,
                    areOptionsExpanded = expanded,
                    accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.WEAK),
                    canReset = true,
                    isAccentHintVisible = true,
                ),
            )

            override fun onBackClick() = Unit

            override fun onToggleOptions() = Unit

            override fun onOptionsExpandedChange(isOpened: Boolean) = Unit

            override fun onPatternChoose(pattern: NotePattern) = Unit

            override fun onTimeSignatureChange(timeSignature: TimeSignature) = Unit

            override fun onBpmChange(bpmDiff: BeatsPerMinuteOffset) = Unit

            override fun onBpmSet(bpm: BeatsPerMinute) = Unit

            override fun onBeatAccentToggle(beatIndex: Int) = Unit

            override fun onWheelHintShow() = Unit

            override fun onReset() = Unit

            override fun onTogglePlay() = Unit

            override fun onBpmMeterClick() = Unit
        },
    )
}

@Preview
@Composable
private fun ExpandedMetronomeScreenPreview() = MetronomeScreenPreview(expanded = true)
