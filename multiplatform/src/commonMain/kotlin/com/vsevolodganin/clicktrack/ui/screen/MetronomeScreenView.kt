package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_accent_hint
import clicktrack.multiplatform.generated.resources.metronome_bpm_meter_tap
import clicktrack.multiplatform.generated.resources.metronome_reset
import clicktrack.multiplatform.generated.resources.metronome_screen_title
import clicktrack.multiplatform.generated.resources.metronome_tempo_wheel
import com.vsevolodganin.clicktrack.metronome.BPM_METER_MIN_TAP_COUNT
import com.vsevolodganin.clicktrack.metronome.BPM_METER_TIME_WINDOW_MILLIS
import com.vsevolodganin.clicktrack.metronome.MetronomeState
import com.vsevolodganin.clicktrack.metronome.MetronomeViewModel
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
import com.vsevolodganin.clicktrack.ui.piece.MeterSettings
import com.vsevolodganin.clicktrack.ui.piece.NumberEditorState
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.SubdivisionsChooser
import com.vsevolodganin.clicktrack.ui.piece.TempoControl
import com.vsevolodganin.clicktrack.ui.piece.finishNumberEditingOnOutsideTouch
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val tempoEditorState = remember { NumberEditorState() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .finishNumberEditingOnOutsideTouch(tempoEditorState),
    ) {
        if (maxWidth > maxHeight) {
            LandscapeContent(viewModel = viewModel, state = state, tempoEditorState = tempoEditorState)
        } else {
            PortraitContent(viewModel = viewModel, state = state, tempoEditorState = tempoEditorState)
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
private fun PortraitContent(viewModel: MetronomeViewModel, state: MetronomeState, tempoEditorState: NumberEditorState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MetronomeBeatIndicator(
            viewModel = viewModel,
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
        )

        Box(modifier = Modifier.weight(1f)) {
            AccentHint(
                isVisible = state.isAccentHintVisible,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        TempoControl(
            bpm = state.bpm,
            onBpmChange = viewModel::onBpmChange,
            onBpmSet = viewModel::onBpmSet,
            editorState = tempoEditorState,
        )

        Spacer(modifier = Modifier.height(24.dp))

        MeterSettings(
            timeSignature = state.timeSignature,
            pattern = state.pattern,
            onTimeSignatureChange = viewModel::onTimeSignatureChange,
            onSubdivisionClick = viewModel::onToggleOptions,
        )

        Spacer(modifier = Modifier.weight(1f))

        PlaybackControls(
            state = state,
            viewModel = viewModel,
        )
    }
}

@Composable
private fun LandscapeContent(viewModel: MetronomeViewModel, state: MetronomeState, tempoEditorState: NumberEditorState) {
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
                    editorState = tempoEditorState,
                )
                MeterSettings(
                    timeSignature = state.timeSignature,
                    pattern = state.pattern,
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
                        .size(208.dp)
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
        val wheel = measurables[0].measure(Constraints())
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
                style = LocalTextStyle.current.copy(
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

private val TAP_WINDOW = BPM_METER_TIME_WINDOW_MILLIS.milliseconds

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
