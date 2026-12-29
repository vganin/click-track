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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalDensity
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
import com.vsevolodganin.clicktrack.model.constantTempo
import com.vsevolodganin.clicktrack.ui.piece.BeatIndicator
import com.vsevolodganin.clicktrack.ui.piece.BpmWheel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.MeterSettings
import com.vsevolodganin.clicktrack.ui.piece.NumberEditorState
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.ResetButton
import com.vsevolodganin.clicktrack.ui.piece.SubdivisionSheet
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
    val canReset = viewModel.state.collectAsState().value?.canReset == true

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(text = stringResource(Res.string.metronome_screen_title)) },
                actions = {
                    ResetButton(
                        onClick = viewModel::onReset,
                        enabled = canReset,
                        description = stringResource(Res.string.metronome_reset),
                    )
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

    SubdivisionSheet(
        isOpened = state.areOptionsExpanded,
        pattern = state.pattern,
        timeSignature = state.timeSignature,
        onPatternChange = viewModel::onPatternChoose,
        onDismiss = { viewModel.onOptionsExpandedChange(false) },
    )
}

@Composable
private fun PortraitContent(viewModel: MetronomeViewModel, state: MetronomeState, tempoEditorState: NumberEditorState) {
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
                    editorState = tempoEditorState,
                )
            },
            meter = {
                MeterSettings(
                    timeSignature = state.timeSignature,
                    pattern = state.pattern,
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
        val playbackHeight = (maxPlaybackHeight - (lacking + 1) / 2).coerceAtLeast(minPlaybackHeight)
        val beatsHeight = (maxBeatsHeight - (lacking - (maxPlaybackHeight - playbackHeight))).coerceAtLeast(minBeatsHeight)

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
private fun LandscapeContent(viewModel: MetronomeViewModel, state: MetronomeState, tempoEditorState: NumberEditorState) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            val scrollState = rememberScrollState()

            LandscapeSettingsLayout(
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
                        modifier = Modifier.padding(top = 4.dp),
                    )
                },
                tempo = {
                    TempoControl(
                        bpm = state.bpm,
                        onBpmChange = viewModel::onBpmChange,
                        onBpmSet = viewModel::onBpmSet,
                        editorState = tempoEditorState,
                    )
                },
                meter = {
                    MeterSettings(
                        timeSignature = state.timeSignature,
                        pattern = state.pattern,
                        onTimeSignatureChange = viewModel::onTimeSignatureChange,
                        onSubdivisionClick = viewModel::onToggleOptions,
                    )
                },
                modifier = Modifier
                    .verticalScroll(scrollState, enabled = scrollState.maxValue > 0)
                    .heightIn(min = maxHeight),
            )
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
private fun LandscapeSettingsLayout(
    beats: @Composable () -> Unit,
    hint: @Composable () -> Unit,
    tempo: @Composable () -> Unit,
    meter: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(beats, hint, tempo, meter),
        modifier = modifier.fillMaxWidth(),
    ) { (beatsMeasurables, hintMeasurables, tempoMeasurables, meterMeasurables), constraints ->
        val width = constraints.maxWidth
        val contentConstraints = Constraints(maxWidth = width)
        val hintPlaceable = hintMeasurables.firstOrNull()?.measure(contentConstraints)
        val tempoPlaceable = tempoMeasurables.first().measure(contentConstraints)
        val meterPlaceable = meterMeasurables.first().measure(contentConstraints)

        val hintHeight = hintPlaceable?.height ?: 0
        val gap = 16.dp.roundToPx()
        val fixedHeight = hintHeight + tempoPlaceable.height + meterPlaceable.height + gap * 2
        val beatsHeight = (constraints.minHeight - fixedHeight)
            .coerceIn(LANDSCAPE_MIN_BEATS_HEIGHT.roundToPx(), LANDSCAPE_MAX_BEATS_HEIGHT.roundToPx())
        val beatsPlaceable = beatsMeasurables.first().measure(Constraints.fixed(width, beatsHeight))

        val contentHeight = fixedHeight + beatsHeight
        val height = maxOf(constraints.minHeight, contentHeight)
        val beatsY = (height - contentHeight) / 2
        val tempoY = beatsY + beatsHeight + hintHeight + gap

        layout(width, height) {
            beatsPlaceable.place(0, beatsY)
            hintPlaceable?.place((width - hintPlaceable.width) / 2, beatsY + beatsHeight)
            tempoPlaceable.place((width - tempoPlaceable.width) / 2, tempoY)
            meterPlaceable.place(0, tempoY + tempoPlaceable.height + gap)
        }
    }
}

@Composable
private fun MetronomeBeatIndicator(viewModel: MetronomeViewModel, state: MetronomeState, modifier: Modifier = Modifier) {
    BeatIndicator(
        tempoCurve = constantTempo(state.bpm),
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
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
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
private val PORTRAIT_MIN_BEATS_HEIGHT = 60.dp
private val LANDSCAPE_MAX_BEATS_HEIGHT = 72.dp
private val LANDSCAPE_MIN_BEATS_HEIGHT = 40.dp
private val PORTRAIT_MIN_GAP = 12.dp
private val PORTRAIT_TEMPO_GAP = 24.dp
private val MAX_WHEEL_SIZE = 208.dp
private val MIN_WHEEL_SIZE = 168.dp
private val TAP_TEXT_SIZE = 16.dp
private val TAP_LINE_HEIGHT = 24.dp
private val TAP_WINDOW = BPM_METER_TIME_WINDOW_MILLIS.milliseconds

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
