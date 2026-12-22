package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.training_create
import clicktrack.multiplatform.generated.resources.training_end_after_time
import clicktrack.multiplatform.generated.resources.training_end_at_tempo
import clicktrack.multiplatform.generated.resources.training_every
import clicktrack.multiplatform.generated.resources.training_longer
import clicktrack.multiplatform.generated.resources.training_reset
import clicktrack.multiplatform.generated.resources.training_screen_title
import clicktrack.multiplatform.generated.resources.training_shorter
import clicktrack.multiplatform.generated.resources.training_slow_down
import clicktrack.multiplatform.generated.resources.training_slow_down_by
import clicktrack.multiplatform.generated.resources.training_speed_up
import clicktrack.multiplatform.generated.resources.training_speed_up_by
import clicktrack.multiplatform.generated.resources.training_starting_tempo
import clicktrack.multiplatform.generated.resources.training_steps
import clicktrack.multiplatform.generated.resources.training_stop_after
import clicktrack.multiplatform.generated.resources.training_stop_at
import clicktrack.multiplatform.generated.resources.training_tempo_range
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.EDITABLE_TIME_RANGE
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.steppedBy
import com.vsevolodganin.clicktrack.model.steppedBySeconds
import com.vsevolodganin.clicktrack.model.withCount
import com.vsevolodganin.clicktrack.training.TrainingClickTrackGenerator
import com.vsevolodganin.clicktrack.training.TrainingEndingKind
import com.vsevolodganin.clicktrack.training.TrainingMode
import com.vsevolodganin.clicktrack.training.TrainingSettings
import com.vsevolodganin.clicktrack.training.TrainingState
import com.vsevolodganin.clicktrack.training.TrainingViewModel
import com.vsevolodganin.clicktrack.training.toValidState
import com.vsevolodganin.clicktrack.ui.piece.CUE_DURATION_TYPES
import com.vsevolodganin.clicktrack.ui.piece.CueStrip
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.NumberEditorState
import com.vsevolodganin.clicktrack.ui.piece.NumberInputFormat
import com.vsevolodganin.clicktrack.ui.piece.ResetButton
import com.vsevolodganin.clicktrack.ui.piece.SegmentedChoice
import com.vsevolodganin.clicktrack.ui.piece.Stepper
import com.vsevolodganin.clicktrack.ui.piece.TempoControl
import com.vsevolodganin.clicktrack.ui.piece.TempoControlSize
import com.vsevolodganin.clicktrack.ui.piece.displayName
import com.vsevolodganin.clicktrack.ui.piece.displayValue
import com.vsevolodganin.clicktrack.ui.piece.finishNumberEditingOnOutsideTouch
import com.vsevolodganin.clicktrack.ui.piece.inputFormat
import com.vsevolodganin.clicktrack.ui.piece.keepInViewWhileEditing
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import com.vsevolodganin.clicktrack.utils.time.toClockString
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrainingScreenView(viewModel: TrainingViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val editorStates = remember { TrainingEditorStates() }

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.training_screen_title)) },
                actions = {
                    ResetButton(
                        onClick = viewModel::onReset,
                        enabled = state.canReset,
                        description = stringResource(Res.string.training_reset),
                    )
                },
            )
        },
        modifier = modifier
            .imePadding()
            .finishNumberEditingOnOutsideTouch(
                editorStates.startingTempo,
                editorStates.tempoChange,
                editorStates.segmentLength,
                editorStates.ending,
            ),
    ) { paddingValues ->
        val contentModifier = Modifier.fillMaxSize().padding(paddingValues)
        if (isSystemInLandscape()) {
            LandscapeContent(viewModel, state, editorStates, contentModifier)
        } else {
            PortraitContent(viewModel, state, editorStates, contentModifier)
        }
    }
}

private class TrainingEditorStates {
    val startingTempo = NumberEditorState()
    val tempoChange = NumberEditorState()
    val segmentLength = NumberEditorState()
    val ending = NumberEditorState()
}

@Composable
private fun PortraitContent(
    viewModel: TrainingViewModel,
    state: TrainingState,
    editorStates: TrainingEditorStates,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(16.dp),
        ) {
            Summary(state = state, stripHeight = 112.dp)
            Form(
                viewModel = viewModel,
                settings = state.settings,
                editorStates = editorStates,
                scrollState = scrollState,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        CreateButton(
            onClick = viewModel::onCreateClick,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun LandscapeContent(
    viewModel: TrainingViewModel,
    state: TrainingState,
    editorStates: TrainingEditorStates,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Summary(state = state, stripHeight = 150.dp)
            CreateButton(onClick = viewModel::onCreateClick)
        }
        Form(
            viewModel = viewModel,
            settings = state.settings,
            editorStates = editorStates,
            scrollState = scrollState,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(vertical = 16.dp),
        )
    }
}

@Composable
private fun Summary(state: TrainingState, stripHeight: Dp, modifier: Modifier = Modifier) {
    val cues = state.clickTrack.cues
    val steps = pluralStringResource(Res.plurals.training_steps, cues.size, cues.size)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CueStrip(
            clickTrack = state.clickTrack,
            modifier = Modifier
                .fillMaxWidth()
                .height(stripHeight),
        )
        FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.alignByBaseline(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(
                        Res.string.training_tempo_range,
                        state.settings.startingTempo.value,
                        (cues.lastOrNull()?.bpm ?: state.settings.startingTempo).value,
                    ),
                    modifier = Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.metronome_bpm_label),
                    modifier = Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = "$steps, ${state.clickTrack.durationInTime.toClockString()}",
                modifier = Modifier.alignByBaseline(),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Form(
    viewModel: TrainingViewModel,
    settings: TrainingSettings,
    editorStates: TrainingEditorStates,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FormRow(
            label = stringResource(Res.string.training_starting_tempo),
            modifier = Modifier.keepInViewWhileEditing(editorStates.startingTempo, scrollState),
        ) {
            TempoControl(
                bpm = settings.startingTempo,
                onBpmChange = { viewModel.onStartingTempoChange(settings.startingTempo + it) },
                onBpmSet = viewModel::onStartingTempoChange,
                editorState = editorStates.startingTempo,
                size = TempoControlSize.SMALL,
            )
        }
        TempoChangeRow(
            viewModel = viewModel,
            settings = settings,
            editorState = editorStates.tempoChange,
            modifier = Modifier.keepInViewWhileEditing(editorStates.tempoChange, scrollState),
        )
        FormRow(
            label = stringResource(Res.string.training_every),
            modifier = Modifier.keepInViewWhileEditing(editorStates.segmentLength, scrollState),
            choice = {
                SegmentedChoice(
                    options = CUE_DURATION_TYPES,
                    selected = settings.segmentLength.type,
                    onSelect = viewModel::onSegmentLengthTypeChange,
                    label = { it.displayName() },
                )
            },
        ) {
            Stepper(
                value = settings.segmentLength.displayValue(),
                onValueSet = { viewModel.onSegmentLengthChange(settings.segmentLength.withCount(it)) },
                onDecrease = { viewModel.onSegmentLengthChange(settings.segmentLength.steppedBy(-1)) },
                onIncrease = { viewModel.onSegmentLengthChange(settings.segmentLength.steppedBy(1)) },
                decreaseDescription = stringResource(Res.string.training_shorter),
                increaseDescription = stringResource(Res.string.training_longer),
                editorState = editorStates.segmentLength,
                format = settings.segmentLength.inputFormat,
                canDecrease = settings.segmentLength.steppedBy(-1) != settings.segmentLength,
                canIncrease = settings.segmentLength.steppedBy(1) != settings.segmentLength,
                minValueWidth = STEPPER_VALUE_WIDTH,
                valueStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
        EndingRow(
            viewModel = viewModel,
            settings = settings,
            editorState = editorStates.ending,
            modifier = Modifier.keepInViewWhileEditing(editorStates.ending, scrollState),
        )
    }
}

@Composable
private fun TempoChangeRow(
    viewModel: TrainingViewModel,
    settings: TrainingSettings,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    val label = when (settings.mode) {
        TrainingMode.INCREASE_TEMPO -> Res.string.training_speed_up_by
        TrainingMode.DECREASE_TEMPO -> Res.string.training_slow_down_by
    }

    FormRow(
        label = stringResource(label),
        modifier = modifier,
        choice = {
            SegmentedChoice(
                options = TrainingMode.entries,
                selected = settings.mode,
                onSelect = viewModel::onModeChange,
                label = {
                    when (it) {
                        TrainingMode.INCREASE_TEMPO -> stringResource(Res.string.training_speed_up)
                        TrainingMode.DECREASE_TEMPO -> stringResource(Res.string.training_slow_down)
                    }
                },
            )
        },
        isChoiceVisible = settings.endingKind == TrainingEndingKind.BY_TIME,
    ) {
        TempoControl(
            bpm = settings.tempoChange,
            onBpmChange = { viewModel.onTempoChangeSet(settings.tempoChange + it) },
            onBpmSet = viewModel::onTempoChangeSet,
            editorState = editorState,
            size = TempoControlSize.SMALL,
            range = TrainingSettings.TEMPO_CHANGE_RANGE,
        )
    }
}

@Composable
private fun EndingRow(
    viewModel: TrainingViewModel,
    settings: TrainingSettings,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    val label = when (settings.endingKind) {
        TrainingEndingKind.BY_TEMPO -> Res.string.training_stop_at
        TrainingEndingKind.BY_TIME -> Res.string.training_stop_after
    }

    FormRow(
        label = stringResource(label),
        modifier = modifier,
        choice = {
            SegmentedChoice(
                options = TrainingEndingKind.entries,
                selected = settings.endingKind,
                onSelect = viewModel::onEndingKindChange,
                label = {
                    when (it) {
                        TrainingEndingKind.BY_TEMPO -> stringResource(Res.string.training_end_at_tempo)
                        TrainingEndingKind.BY_TIME -> stringResource(Res.string.training_end_after_time)
                    }
                },
            )
        },
    ) {
        when (settings.endingKind) {
            TrainingEndingKind.BY_TEMPO -> TempoControl(
                bpm = settings.endingTempo,
                onBpmChange = { viewModel.onEndingTempoChange(settings.endingTempo + it) },
                onBpmSet = viewModel::onEndingTempoChange,
                editorState = editorState,
                size = TempoControlSize.SMALL,
            )
            TrainingEndingKind.BY_TIME -> Stepper(
                value = settings.endingTime.toClockString(),
                onValueSet = { viewModel.onEndingTimeChange(it.seconds.coerceIn(EDITABLE_TIME_RANGE)) },
                onDecrease = { viewModel.onEndingTimeChange(settings.endingTime.steppedBySeconds(-1)) },
                onIncrease = { viewModel.onEndingTimeChange(settings.endingTime.steppedBySeconds(1)) },
                decreaseDescription = stringResource(Res.string.training_shorter),
                increaseDescription = stringResource(Res.string.training_longer),
                editorState = editorState,
                format = NumberInputFormat.CLOCK,
                canDecrease = settings.endingTime > EDITABLE_TIME_RANGE.start,
                canIncrease = settings.endingTime < EDITABLE_TIME_RANGE.endInclusive,
                minValueWidth = STEPPER_VALUE_WIDTH,
                valueStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun FormRow(
    label: String,
    modifier: Modifier = Modifier,
    choice: (@Composable () -> Unit)? = null,
    isChoiceVisible: Boolean = true,
    control: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 12.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(top = 4.dp, end = 8.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                control()
            }
            choice?.let {
                AnimatedVisibility(visible = isChoiceVisible) {
                    Box(modifier = Modifier.padding(bottom = 12.dp)) { it() }
                }
            }
        }
    }
}

@Composable
private fun CreateButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(text = stringResource(Res.string.training_create), style = MaterialTheme.typography.titleMedium)
    }
}

private val STEPPER_VALUE_WIDTH = 54.dp

@Preview
@Composable
fun TrainingScreenPreview() = PreviewWith(endingKind = TrainingEndingKind.BY_TEMPO, mode = TrainingMode.INCREASE_TEMPO)

@Preview
@Composable
fun TrainingScreenEndingAfterTimePreview() = PreviewWith(endingKind = TrainingEndingKind.BY_TIME, mode = TrainingMode.DECREASE_TEMPO)

@Composable
private fun PreviewWith(endingKind: TrainingEndingKind, mode: TrainingMode) = ClickTrackTheme {
    TrainingScreenView(
        viewModel = object : TrainingViewModel {
            private val settings = TrainingSettings(
                startingTempo = 120.bpm,
                mode = mode,
                tempoChange = 5.bpm,
                segmentLength = CueDuration.Measures(4),
                endingKind = endingKind,
            )

            override val state: StateFlow<TrainingState> = MutableStateFlow(
                TrainingState(
                    settings = settings,
                    clickTrack = TrainingClickTrackGenerator().generate(settings.toValidState(), name = ""),
                    canReset = true,
                ),
            )

            override fun onBackClick() = Unit

            override fun onCreateClick() = Unit

            override fun onReset() = Unit

            override fun onStartingTempoChange(tempo: BeatsPerMinute) = Unit

            override fun onTempoChangeSet(tempoChange: BeatsPerMinute) = Unit

            override fun onModeChange(mode: TrainingMode) = Unit

            override fun onSegmentLengthChange(segmentLength: CueDuration) = Unit

            override fun onSegmentLengthTypeChange(type: CueDuration.Type) = Unit

            override fun onEndingKindChange(kind: TrainingEndingKind) = Unit

            override fun onEndingTempoChange(tempo: BeatsPerMinute) = Unit

            override fun onEndingTimeChange(time: Duration) = Unit
        },
    )
}
