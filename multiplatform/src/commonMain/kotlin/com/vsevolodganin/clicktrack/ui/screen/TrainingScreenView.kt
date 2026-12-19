package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_duration_beats
import clicktrack.multiplatform.generated.resources.cue_duration_measures
import clicktrack.multiplatform.generated.resources.cue_duration_time
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import clicktrack.multiplatform.generated.resources.metronome_time_signature
import clicktrack.multiplatform.generated.resources.training_chart_tempo
import clicktrack.multiplatform.generated.resources.training_create_and_play
import clicktrack.multiplatform.generated.resources.training_decrease_by
import clicktrack.multiplatform.generated.resources.training_ending
import clicktrack.multiplatform.generated.resources.training_ending_must_be_above
import clicktrack.multiplatform.generated.resources.training_ending_must_be_below
import clicktrack.multiplatform.generated.resources.training_increase_by
import clicktrack.multiplatform.generated.resources.training_invalid_tempo
import clicktrack.multiplatform.generated.resources.training_length_beats
import clicktrack.multiplatform.generated.resources.training_length_measures
import clicktrack.multiplatform.generated.resources.training_max_tempo
import clicktrack.multiplatform.generated.resources.training_min_tempo
import clicktrack.multiplatform.generated.resources.training_more_options
import clicktrack.multiplatform.generated.resources.training_nothing_to_play
import clicktrack.multiplatform.generated.resources.training_play_for
import clicktrack.multiplatform.generated.resources.training_preset_endurance
import clicktrack.multiplatform.generated.resources.training_preset_pyramid
import clicktrack.multiplatform.generated.resources.training_preset_slow_down
import clicktrack.multiplatform.generated.resources.training_preset_speed_builder
import clicktrack.multiplatform.generated.resources.training_preset_warm_up
import clicktrack.multiplatform.generated.resources.training_preview
import clicktrack.multiplatform.generated.resources.training_ramp_shape
import clicktrack.multiplatform.generated.resources.training_screen_title
import clicktrack.multiplatform.generated.resources.training_sentence_every
import clicktrack.multiplatform.generated.resources.training_sentence_for
import clicktrack.multiplatform.generated.resources.training_sentence_slow_down_by
import clicktrack.multiplatform.generated.resources.training_sentence_speed_up_by
import clicktrack.multiplatform.generated.resources.training_sentence_start
import clicktrack.multiplatform.generated.resources.training_sentence_until
import clicktrack.multiplatform.generated.resources.training_shape_linear
import clicktrack.multiplatform.generated.resources.training_shape_linear_hint
import clicktrack.multiplatform.generated.resources.training_shape_pyramid
import clicktrack.multiplatform.generated.resources.training_shape_pyramid_hint
import clicktrack.multiplatform.generated.resources.training_shape_sawtooth
import clicktrack.multiplatform.generated.resources.training_shape_sawtooth_hint
import clicktrack.multiplatform.generated.resources.training_slow_down
import clicktrack.multiplatform.generated.resources.training_speed_up
import clicktrack.multiplatform.generated.resources.training_starting_tempo
import clicktrack.multiplatform.generated.resources.training_step_length
import clicktrack.multiplatform.generated.resources.training_steps
import clicktrack.multiplatform.generated.resources.training_stop_preview
import clicktrack.multiplatform.generated.resources.training_time_signature_more
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultBeatsDuration
import com.vsevolodganin.clicktrack.model.DefaultMeasuresDuration
import com.vsevolodganin.clicktrack.model.DefaultTimeDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.training.TRAINING_PREVIEW_BEATS_PER_STEP
import com.vsevolodganin.clicktrack.training.TrainingEditState
import com.vsevolodganin.clicktrack.training.TrainingEditState.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingPreset
import com.vsevolodganin.clicktrack.training.TrainingPreview
import com.vsevolodganin.clicktrack.training.TrainingRampShape
import com.vsevolodganin.clicktrack.training.TrainingViewModel
import com.vsevolodganin.clicktrack.ui.piece.BpmEditAction
import com.vsevolodganin.clicktrack.ui.piece.BpmEditButton
import com.vsevolodganin.clicktrack.ui.piece.BpmEditorState
import com.vsevolodganin.clicktrack.ui.piece.BpmNumber
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.ExpandableChevron
import com.vsevolodganin.clicktrack.ui.piece.RepeatingIconButton
import com.vsevolodganin.clicktrack.ui.piece.TimeSignatureEditDialog
import com.vsevolodganin.clicktrack.ui.piece.animateMorphProgress
import com.vsevolodganin.clicktrack.ui.piece.finishBpmEditingOnOutsideTouch
import com.vsevolodganin.clicktrack.ui.piece.rememberBpmEditorState
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class TrainingField {
    STARTING_TEMPO,
    TEMPO_CHANGE,
    SEGMENT_LENGTH,
    ENDING,
}

@Composable
fun TrainingScreenView(viewModel: TrainingViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val bpmEditorState = rememberBpmEditorState()

    BoxWithConstraints(modifier = modifier.finishBpmEditingOnOutsideTouch(bpmEditorState)) {
        val isLandscape = maxWidth > maxHeight

        Scaffold(
            topBar = {
                DarkTopAppBarWithBack(
                    onBackClick = viewModel::onBackClick,
                    title = { Text(stringResource(Res.string.training_screen_title)) },
                )
            },
            bottomBar = {
                if (!isLandscape) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        ActionButtons(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
            },
        ) { paddingValues ->
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PresetRow(
                            selected = state.matchingPreset,
                            onSelect = viewModel::onPresetSelect,
                        )
                        RampCard(
                            state = state,
                            modifier = Modifier.weight(1f),
                            chartModifier = Modifier.weight(1f),
                        )
                        DirectionToggle(
                            mode = state.mode,
                            onModeSelect = viewModel::onModeSelect,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Form(viewModel = viewModel, state = state, bpmEditorState = bpmEditorState, isCompact = true)
                        }
                        ActionButtons(
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .fillMaxWidth(),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .padding(paddingValues)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PresetRow(
                        selected = state.matchingPreset,
                        onSelect = viewModel::onPresetSelect,
                    )
                    RampCard(
                        state = state,
                        chartModifier = Modifier.height(112.dp),
                    )
                    DirectionToggle(
                        mode = state.mode,
                        onModeSelect = viewModel::onModeSelect,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Form(viewModel = viewModel, state = state, bpmEditorState = bpmEditorState, isCompact = false)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Form(
    viewModel: TrainingViewModel,
    state: TrainingEditState,
    bpmEditorState: BpmEditorState,
    isCompact: Boolean,
) {
    var selectedField by rememberSaveable { mutableStateOf(TrainingField.STARTING_TEMPO) }

    Sentence(
        state = state,
        selectedField = selectedField,
        onFieldSelect = { selectedField = it },
        isCompact = isCompact,
        modifier = Modifier.padding(vertical = if (isCompact) 0.dp else 4.dp),
    )

    FieldEditor(
        field = selectedField,
        state = state,
        viewModel = viewModel,
        bpmEditorState = bpmEditorState,
        modifier = Modifier.fillMaxWidth(),
    )

    ErrorMessage(state = state)

    MoreOptions(state = state, viewModel = viewModel)
}

@Composable
private fun PresetRow(selected: TrainingPreset?, onSelect: (TrainingPreset) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (preset in TrainingPreset.entries) {
            FilterChip(
                selected = preset == selected,
                onClick = { onSelect(preset) },
                label = { Text(stringResource(preset.title)) },
            )
        }
    }
}

@Composable
private fun RampCard(state: TrainingEditState, modifier: Modifier = Modifier, chartModifier: Modifier = Modifier) {
    val preview = state.preview?.takeIf { it.steps.isNotEmpty() }
    val bpms = preview?.steps?.map { it.bpm }.orEmpty()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.training_chart_tempo),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = rampHeadline(bpms, state.mode) ?: "—",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = " " + stringResource(Res.string.metronome_bpm_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = pluralStringResource(Res.plurals.training_steps, bpms.size, bpms.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = (preview?.totalDuration ?: Duration.ZERO).formatClock(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (preview != null) {
                RampChart(
                    preview = preview,
                    activeStepIndex = previewStepIndex(preview, state.previewProgress),
                    modifier = chartModifier.fillMaxWidth(),
                )
            } else {
                Box(
                    modifier = chartModifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.training_nothing_to_play),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (bpms.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${bpms.first().bpm.tempoMarking.displayName} → ${rampExtreme(bpms, state.mode).bpm.tempoMarking.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RampChart(preview: TrainingPreview, activeStepIndex: Int?, modifier: Modifier = Modifier) {
    val playedColor = MaterialTheme.colorScheme.primary
    val activeColor = MaterialTheme.colorScheme.onSurface
    val upcomingColor = if (activeStepIndex == null) playedColor else playedColor.copy(alpha = RAMP_UPCOMING_ALPHA)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val steps = preview.steps
        val totalSeconds = preview.totalDuration.inWholeMilliseconds.toFloat().coerceAtLeast(1f)
        val highest = steps.maxOf { it.bpm }
        val lowest = steps.minOf { it.bpm }
        val floor = (lowest - maxOf(RAMP_MIN_HEADROOM_BPM, (highest - lowest) * RAMP_HEADROOM_FRACTION)).coerceAtLeast(0f)
        val span = (highest - floor).coerceAtLeast(1f)
        val gap = RAMP_BAR_GAP.toPx()
        val radius = CornerRadius(RAMP_BAR_RADIUS.toPx())
        val baseline = size.height - 1.dp.toPx()

        var x = 0f
        steps.forEachIndexed { index, step ->
            val barColor = when {
                activeStepIndex == null -> upcomingColor
                index < activeStepIndex -> playedColor
                index == activeStepIndex -> activeColor
                else -> upcomingColor
            }
            val width = size.width * step.duration.inWholeMilliseconds / totalSeconds
            val height = baseline * (RAMP_MIN_BAR_FRACTION + (1f - RAMP_MIN_BAR_FRACTION) * (step.bpm - floor) / span)
            val barWidth = (width - gap).coerceAtLeast(1.dp.toPx())
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, baseline - height),
                size = Size(barWidth, height),
                cornerRadius = radius,
            )
            drawRect(
                color = barColor,
                topLeft = Offset(x, baseline - radius.y),
                size = Size(barWidth, radius.y),
            )
            x += width
        }

        drawLine(
            color = baselineColor,
            start = Offset(0f, baseline),
            end = Offset(size.width, baseline),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@Composable
private fun previewStepIndex(preview: TrainingPreview, progress: PlayProgress?): Int? {
    val boundaries = remember(preview) {
        preview.steps.runningFold(Duration.ZERO) { position, step -> position + step.bpm.bpm.interval * TRAINING_PREVIEW_BEATS_PER_STEP }
    }
    var index by remember(preview, progress) { mutableStateOf<Int?>(null) }

    LaunchedEffect(boundaries, progress) {
        progress ?: return@LaunchedEffect
        while (true) {
            val position = progress.realPosition
            index = boundaries.indexOfLast { it <= position }.takeIf { it in preview.steps.indices }
            if (progress.isPaused) break
            withFrameMillis { }
        }
    }

    return index
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DirectionToggle(mode: TrainingMode, onModeSelect: (TrainingMode) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        TrainingMode.entries.forEachIndexed { index, entry ->
            SegmentedButton(
                selected = mode == entry,
                onClick = { onModeSelect(entry) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = TrainingMode.entries.size),
                icon = {
                    Icon(
                        imageVector = when (entry) {
                            TrainingMode.INCREASE_TEMPO -> Icons.AutoMirrored.Filled.TrendingUp
                            TrainingMode.DECREASE_TEMPO -> Icons.AutoMirrored.Filled.TrendingDown
                        },
                        contentDescription = null,
                        modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
                    )
                },
            ) {
                Text(
                    stringResource(
                        when (entry) {
                            TrainingMode.INCREASE_TEMPO -> Res.string.training_speed_up
                            TrainingMode.DECREASE_TEMPO -> Res.string.training_slow_down
                        },
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sentence(
    state: TrainingEditState,
    selectedField: TrainingField,
    onFieldSelect: (TrainingField) -> Unit,
    isCompact: Boolean,
    modifier: Modifier = Modifier,
) {
    val bpmLabel = stringResource(Res.string.metronome_bpm_label)
    val textStyle = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge

    @Composable
    fun Words(text: String) {
        Text(
            text = text,
            style = textStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    @Composable
    fun Token(field: TrainingField, text: String, isError: Boolean = false) {
        SentenceToken(
            text = text,
            isSelected = selectedField == field,
            isError = isError,
            textStyle = textStyle,
            onClick = { onFieldSelect(field) },
        )
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Words(stringResource(Res.string.training_sentence_start))
        Token(
            field = TrainingField.STARTING_TEMPO,
            text = "${state.startingTempo} $bpmLabel",
            isError = TrainingEditState.Error.STARTING_TEMPO in state.errors,
        )
        Words(
            stringResource(
                when (state.mode) {
                    TrainingMode.INCREASE_TEMPO -> Res.string.training_sentence_speed_up_by
                    TrainingMode.DECREASE_TEMPO -> Res.string.training_sentence_slow_down_by
                },
            ),
        )
        Token(
            field = TrainingField.TEMPO_CHANGE,
            text = "${state.tempoChange} $bpmLabel",
            isError = TrainingEditState.Error.TEMPO_CHANGE in state.errors,
        )
        Words(stringResource(Res.string.training_sentence_every))
        Token(field = TrainingField.SEGMENT_LENGTH, text = segmentLengthText(state.segmentLength))
        when (val ending = state.ending) {
            is TrainingEditState.Ending.ByTempo -> {
                Words(stringResource(Res.string.training_sentence_until))
                Token(
                    field = TrainingField.ENDING,
                    text = "${ending.endingTempo} $bpmLabel",
                    isError = TrainingEditState.Error.ENDING_TEMPO in state.errors ||
                        TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE in state.errors,
                )
            }
            is TrainingEditState.Ending.ByTime -> {
                Words(stringResource(Res.string.training_sentence_for))
                Token(field = TrainingField.ENDING, text = ending.duration.formatClock())
            }
        }
    }
}

@Composable
private fun SentenceToken(text: String, isSelected: Boolean, isError: Boolean, textStyle: TextStyle, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.primary.copy(alpha = 0.24f) else colors.surfaceContainerHigh,
        border = when {
            isError -> BorderStroke(2.dp, colors.error)
            isSelected -> BorderStroke(2.dp, colors.primary)
            else -> null
        },
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 44.dp)) {
            Text(
                text = text,
                style = textStyle,
                fontWeight = FontWeight.Bold,
                color = if (isError) colors.error else colors.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
private fun FieldEditor(
    field: TrainingField,
    state: TrainingEditState,
    viewModel: TrainingViewModel,
    bpmEditorState: BpmEditorState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val label = stringResource(
                when (field) {
                    TrainingField.STARTING_TEMPO -> Res.string.training_starting_tempo
                    TrainingField.TEMPO_CHANGE -> when (state.mode) {
                        TrainingMode.INCREASE_TEMPO -> Res.string.training_increase_by
                        TrainingMode.DECREASE_TEMPO -> Res.string.training_decrease_by
                    }
                    TrainingField.SEGMENT_LENGTH -> Res.string.training_step_length
                    TrainingField.ENDING -> Res.string.training_ending
                },
            )
            val hint = when (field) {
                TrainingField.STARTING_TEMPO -> state.startingTempo.bpm.tempoMarking.displayName
                TrainingField.ENDING -> (state.ending as? TrainingEditState.Ending.ByTempo)?.endingTempo?.bpm?.tempoMarking?.displayName
                else -> null
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hint != null) {
                    Text(text = hint, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            when (field) {
                TrainingField.SEGMENT_LENGTH -> ChipRow(
                    items = CueDuration.Type.entries,
                    selected = state.activeSegmentLengthType,
                    onSelect = viewModel::onSegmentLengthTypeChange,
                    label = { type ->
                        stringResource(
                            when (type) {
                                CueDuration.Type.BEATS -> Res.string.cue_duration_beats
                                CueDuration.Type.MEASURES -> Res.string.cue_duration_measures
                                CueDuration.Type.TIME -> Res.string.cue_duration_time
                            },
                        )
                    },
                )
                TrainingField.ENDING -> ChipRow(
                    items = TrainingEndingKind.entries,
                    selected = state.activeEndingKind,
                    onSelect = viewModel::onEndingKindChange,
                    label = { kind ->
                        stringResource(
                            when (kind) {
                                TrainingEndingKind.BY_TEMPO -> when (state.mode) {
                                    TrainingMode.INCREASE_TEMPO -> Res.string.training_max_tempo
                                    TrainingMode.DECREASE_TEMPO -> Res.string.training_min_tempo
                                }
                                TrainingEndingKind.BY_TIME -> Res.string.training_play_for
                            },
                        )
                    },
                )
                else -> Unit
            }

            key(field, state.activeSegmentLengthType, state.activeEndingKind) {
                when (field) {
                    TrainingField.STARTING_TEMPO -> BpmStepper(
                        value = state.startingTempo,
                        onValueChange = viewModel::onStartingTempoChange,
                        bpmEditorState = bpmEditorState,
                    )
                    TrainingField.TEMPO_CHANGE -> BpmStepper(
                        value = state.tempoChange,
                        onValueChange = viewModel::onTempoChangeChange,
                        bpmEditorState = bpmEditorState,
                    )
                    TrainingField.SEGMENT_LENGTH -> SegmentLengthStepper(
                        value = state.segmentLength,
                        onValueChange = viewModel::onSegmentLengthChange,
                    )
                    TrainingField.ENDING -> when (val ending = state.ending) {
                        is TrainingEditState.Ending.ByTempo -> BpmStepper(
                            value = ending.endingTempo,
                            onValueChange = { viewModel.onEndingChange(TrainingEditState.Ending.ByTempo(it)) },
                            bpmEditorState = bpmEditorState,
                        )
                        is TrainingEditState.Ending.ByTime -> DurationStepper(
                            value = ending.duration,
                            smallStep = ENDING_SMALL_STEP,
                            largeStep = ENDING_LARGE_STEP,
                            onValueChange = { viewModel.onEndingChange(TrainingEditState.Ending.ByTime(it)) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(items: List<T>, selected: T, onSelect: (T) -> Unit, label: @Composable (T) -> String) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (item in items) {
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) },
            )
        }
    }
}

@Composable
private fun BpmStepper(value: Int, onValueChange: (Int) -> Unit, bpmEditorState: BpmEditorState) {
    val range = BeatsPerMinute.VALID_TEMPO_RANGE
    val coerced = value.coerceIn(range)
    val morphProgress = bpmEditorState.animateMorphProgress()
    val isEditing = bpmEditorState.isEditing
    val step = { delta: Int -> onValueChange((coerced + delta).coerceIn(range)) }

    StepperRow(
        largeDown = {
            TextStepButton(
                text = "−$BPM_LARGE_STEP",
                onClick = { step(-BPM_LARGE_STEP) },
                enabled = !isEditing && coerced > range.first,
                modifier = Modifier.alpha(1f - morphProgress),
            )
        },
        smallDown = {
            BpmEditButton(
                action = BpmEditAction.CANCEL,
                bpmEditorState = bpmEditorState,
                morphProgress = morphProgress,
                onStep = { step(-1) },
                canStep = coerced > range.first,
                stepDescription = stringResource(Res.string.metronome_decrease_bpm),
                size = STEP_BUTTON_SIZE,
            )
        },
        value = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BpmNumber(
                    bpm = coerced.bpm,
                    onBpmSet = { onValueChange(it.value) },
                    bpmEditorState = bpmEditorState,
                    textStyle = StepperValueStyle(),
                )
                Text(
                    text = stringResource(Res.string.metronome_bpm_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        smallUp = {
            BpmEditButton(
                action = BpmEditAction.CONFIRM,
                bpmEditorState = bpmEditorState,
                morphProgress = morphProgress,
                onStep = { step(1) },
                canStep = coerced < range.last,
                stepDescription = stringResource(Res.string.metronome_increase_bpm),
                size = STEP_BUTTON_SIZE,
            )
        },
        largeUp = {
            TextStepButton(
                text = "+$BPM_LARGE_STEP",
                onClick = { step(BPM_LARGE_STEP) },
                enabled = !isEditing && coerced < range.last,
                modifier = Modifier.alpha(1f - morphProgress),
            )
        },
    )
}

@Composable
private fun SegmentLengthStepper(value: CueDuration, onValueChange: (CueDuration) -> Unit) {
    when (value) {
        is CueDuration.Beats -> CountStepper(
            value = value.value,
            text = pluralStringResource(Res.plurals.training_length_beats, value.value, value.value),
            onValueChange = { onValueChange(CueDuration.Beats(it)) },
        )
        is CueDuration.Measures -> CountStepper(
            value = value.value,
            text = pluralStringResource(Res.plurals.training_length_measures, value.value, value.value),
            onValueChange = { onValueChange(CueDuration.Measures(it)) },
        )
        is CueDuration.Time -> DurationStepper(
            value = value.value,
            smallStep = SEGMENT_SMALL_STEP,
            largeStep = SEGMENT_LARGE_STEP,
            onValueChange = { onValueChange(CueDuration.Time(it)) },
        )
    }
}

@Composable
private fun CountStepper(value: Int, text: String, onValueChange: (Int) -> Unit) {
    val step = { delta: Int -> onValueChange((value + delta).coerceIn(MIN_COUNT, MAX_COUNT)) }
    StepperRow(
        largeDown = { TextStepButton("−$COUNT_LARGE_STEP", { step(-COUNT_LARGE_STEP) }, value > MIN_COUNT) },
        smallDown = { TextStepButton("−1", { step(-1) }, value > MIN_COUNT) },
        value = { StepperValueText(text) },
        smallUp = { TextStepButton("+1", { step(1) }, value < MAX_COUNT) },
        largeUp = { TextStepButton("+$COUNT_LARGE_STEP", { step(COUNT_LARGE_STEP) }, value < MAX_COUNT) },
    )
}

@Composable
private fun DurationStepper(value: Duration, smallStep: Duration, largeStep: Duration, onValueChange: (Duration) -> Unit) {
    val step = { delta: Duration -> onValueChange((value + delta).coerceIn(smallStep, MAX_DURATION)) }
    StepperRow(
        largeDown = { TextStepButton("−${largeStep.formatStep()}", { step(-largeStep) }, value > smallStep) },
        smallDown = { TextStepButton("−${smallStep.formatStep()}", { step(-smallStep) }, value > smallStep) },
        value = { StepperValueText(value.formatClock()) },
        smallUp = { TextStepButton("+${smallStep.formatStep()}", { step(smallStep) }, value < MAX_DURATION) },
        largeUp = { TextStepButton("+${largeStep.formatStep()}", { step(largeStep) }, value < MAX_DURATION) },
    )
}

@Composable
private fun StepperRow(
    largeDown: @Composable () -> Unit,
    smallDown: @Composable () -> Unit,
    value: @Composable () -> Unit,
    smallUp: @Composable () -> Unit,
    largeUp: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        largeDown()
        smallDown()
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            value()
        }
        smallUp()
        largeUp()
    }
}

@Composable
private fun TextStepButton(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    RepeatingIconButton(
        onClick = onClick,
        enabled = enabled,
        size = STEP_BUTTON_SIZE,
        modifier = modifier,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StepperValueText(text: String) {
    Text(
        text = text,
        style = StepperValueStyle(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StepperValueStyle() = MaterialTheme.typography.headlineMedium.copy(
    fontWeight = FontWeight.Bold,
    fontFeatureSettings = "tnum",
    textAlign = TextAlign.Center,
)

@Composable
private fun ErrorMessage(state: TrainingEditState) {
    val range = BeatsPerMinute.VALID_TEMPO_RANGE
    val message = when {
        TrainingEditState.Error.ENDING_TEMPO_UNREACHABLE in state.errors -> stringResource(
            when (state.mode) {
                TrainingMode.INCREASE_TEMPO -> Res.string.training_ending_must_be_above
                TrainingMode.DECREASE_TEMPO -> Res.string.training_ending_must_be_below
            },
            state.startingTempo,
        )
        state.errors.isNotEmpty() -> stringResource(Res.string.training_invalid_tempo, range.first, range.last)
        else -> return
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreOptions(state: TrainingEditState, viewModel: TrainingViewModel) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isTimeSignatureDialogShown by rememberSaveable { mutableStateOf(false) }
    val timeSignature = state.timeSignature

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.training_more_options),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${stringResource(state.rampShape.title)} · ${timeSignature.format()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                ExpandableChevron(isExpanded = isExpanded)
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OptionLabel(stringResource(Res.string.training_ramp_shape))
                    ChipRow(
                        items = TrainingRampShape.entries,
                        selected = state.rampShape,
                        onSelect = viewModel::onRampShapeSelect,
                        label = { stringResource(it.title) },
                    )
                    Text(
                        text = stringResource(state.rampShape.hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(4.dp))

                    OptionLabel(stringResource(Res.string.metronome_time_signature))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (common in COMMON_TIME_SIGNATURES) {
                            FilterChip(
                                selected = common == timeSignature,
                                onClick = { viewModel.onTimeSignatureChange(common) },
                                label = { Text(common.format()) },
                            )
                        }
                        val isCustom = timeSignature !in COMMON_TIME_SIGNATURES
                        FilterChip(
                            selected = isCustom,
                            onClick = { isTimeSignatureDialogShown = true },
                            label = {
                                Text(
                                    if (isCustom) {
                                        "${timeSignature.format()} …"
                                    } else {
                                        stringResource(Res.string.training_time_signature_more)
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (isTimeSignatureDialogShown) {
        TimeSignatureEditDialog(
            value = timeSignature,
            onValueChange = viewModel::onTimeSignatureChange,
            onDismissRequest = { isTimeSignatureDialogShown = false },
        )
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ActionButtons(state: TrainingEditState, viewModel: TrainingViewModel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviewButton(
            isPlaying = state.isPreviewPlaying,
            enabled = state.isPreviewPlaying || state.errors.isEmpty(),
            onClick = viewModel::onPreviewToggle,
        )
        CreateAndPlayButton(
            enabled = state.errors.isEmpty(),
            onClick = viewModel::onAcceptClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PreviewButton(isPlaying: Boolean, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 56.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(
            text = stringResource(if (isPlaying) Res.string.training_stop_preview else Res.string.training_preview),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun CreateAndPlayButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = stringResource(Res.string.training_create_and_play), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun segmentLengthText(segmentLength: CueDuration): String = when (segmentLength) {
    is CueDuration.Beats -> pluralStringResource(Res.plurals.training_length_beats, segmentLength.value, segmentLength.value)
    is CueDuration.Measures -> pluralStringResource(Res.plurals.training_length_measures, segmentLength.value, segmentLength.value)
    is CueDuration.Time -> segmentLength.value.formatClock()
}

private fun rampExtreme(bpms: List<Int>, mode: TrainingMode): Int = when (mode) {
    TrainingMode.INCREASE_TEMPO -> bpms.max()
    TrainingMode.DECREASE_TEMPO -> bpms.min()
}

private fun rampHeadline(bpms: List<Int>, mode: TrainingMode): String? {
    if (bpms.isEmpty()) return null
    val first = bpms.first()
    val last = bpms.last()
    val extreme = rampExtreme(bpms, mode)
    return if (extreme != first && extreme != last) "$first → $extreme → $last" else "$first → $last"
}

private fun TimeSignature.format(): String = "$noteCount/$noteValue"

private val TrainingPreset.title: StringResource
    get() = when (this) {
        TrainingPreset.WARM_UP -> Res.string.training_preset_warm_up
        TrainingPreset.SPEED_BUILDER -> Res.string.training_preset_speed_builder
        TrainingPreset.ENDURANCE -> Res.string.training_preset_endurance
        TrainingPreset.SLOW_DOWN -> Res.string.training_preset_slow_down
        TrainingPreset.PYRAMID -> Res.string.training_preset_pyramid
    }

private val TrainingRampShape.title: StringResource
    get() = when (this) {
        TrainingRampShape.LINEAR -> Res.string.training_shape_linear
        TrainingRampShape.PYRAMID -> Res.string.training_shape_pyramid
        TrainingRampShape.SAWTOOTH -> Res.string.training_shape_sawtooth
    }

private val TrainingRampShape.hint: StringResource
    get() = when (this) {
        TrainingRampShape.LINEAR -> Res.string.training_shape_linear_hint
        TrainingRampShape.PYRAMID -> Res.string.training_shape_pyramid_hint
        TrainingRampShape.SAWTOOTH -> Res.string.training_shape_sawtooth_hint
    }

private val COMMON_TIME_SIGNATURES = listOf(
    TimeSignature(3, 4),
    TimeSignature(4, 4),
    TimeSignature(5, 4),
    TimeSignature(6, 8),
)

private fun Duration.formatClock(): String = toComponents { minutes, seconds, _ ->
    "$minutes:${seconds.toString().padStart(2, '0')}"
}

private fun Duration.formatStep(): String = if (inWholeSeconds % 60 == 0L) "${inWholeMinutes}m" else "${inWholeSeconds}s"

private val STEP_BUTTON_SIZE = 48.dp
private val RAMP_BAR_GAP = 2.dp
private val RAMP_BAR_RADIUS = 3.dp
private const val RAMP_MIN_BAR_FRACTION = 0.14f
private const val RAMP_UPCOMING_ALPHA = 0.4f
private const val RAMP_HEADROOM_FRACTION = 0.35f
private const val RAMP_MIN_HEADROOM_BPM = 10f
private const val BPM_LARGE_STEP = 5
private const val COUNT_LARGE_STEP = 4
private const val MIN_COUNT = 1
private const val MAX_COUNT = 64
private val SEGMENT_SMALL_STEP = 5.seconds
private val SEGMENT_LARGE_STEP = 30.seconds
private val ENDING_SMALL_STEP = 15.seconds
private val ENDING_LARGE_STEP = 1.minutes
private val MAX_DURATION = 60.minutes

@Preview
@Composable
fun TrainingScreenPreview() = ClickTrackTheme {
    TrainingScreenView(viewModel = PreviewTrainingViewModel())
}

private class PreviewTrainingViewModel : TrainingViewModel {
    override val state: StateFlow<TrainingEditState> = MutableStateFlow(
        TrainingEditState(
            startingTempo = 120,
            mode = TrainingMode.INCREASE_TEMPO,
            activeSegmentLengthType = CueDuration.Type.MEASURES,
            segmentLengthBeats = DefaultBeatsDuration,
            segmentLengthMeasures = DefaultMeasuresDuration,
            segmentLengthTime = DefaultTimeDuration,
            tempoChange = 5,
            activeEndingKind = TrainingEndingKind.BY_TEMPO,
            endingByTempo = TrainingEditState.Ending.ByTempo(160),
            endingByTime = TrainingEditState.Ending.ByTime(5.minutes),
            errors = emptySet(),
            preview = TrainingPreview(
                steps = (120..160 step 5).map { bpm -> TrainingPreview.Step(bpm = bpm, duration = (240.0 / bpm).seconds) },
            ),
        ),
    )

    override fun onBackClick() = Unit

    override fun onAcceptClick() = Unit

    override fun onStartingTempoChange(startingTempo: Int) = Unit

    override fun onModeSelect(mode: TrainingMode) = Unit

    override fun onSegmentLengthChange(segmentLength: CueDuration) = Unit

    override fun onSegmentLengthTypeChange(segmentLengthType: CueDuration.Type) = Unit

    override fun onTempoChangeChange(tempoChange: Int) = Unit

    override fun onEndingChange(ending: TrainingEditState.Ending) = Unit

    override fun onEndingKindChange(endingKind: TrainingEndingKind) = Unit

    override fun onTimeSignatureChange(timeSignature: TimeSignature) = Unit

    override fun onRampShapeSelect(rampShape: TrainingRampShape) = Unit

    override fun onPresetSelect(preset: TrainingPreset) = Unit

    override fun onPreviewToggle() = Unit
}
