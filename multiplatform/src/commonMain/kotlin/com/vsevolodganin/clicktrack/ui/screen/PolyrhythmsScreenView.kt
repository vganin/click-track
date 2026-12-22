package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
import clicktrack.multiplatform.generated.resources.general_type_number
import clicktrack.multiplatform.generated.resources.polyrhythms_against
import clicktrack.multiplatform.generated.resources.polyrhythms_description
import clicktrack.multiplatform.generated.resources.polyrhythms_fewer_inner_beats
import clicktrack.multiplatform.generated.resources.polyrhythms_fewer_outer_beats
import clicktrack.multiplatform.generated.resources.polyrhythms_more_inner_beats
import clicktrack.multiplatform.generated.resources.polyrhythms_more_outer_beats
import clicktrack.multiplatform.generated.resources.polyrhythms_reset
import clicktrack.multiplatform.generated.resources.polyrhythms_screen_title
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsState
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsViewModel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.NumberControl
import com.vsevolodganin.clicktrack.ui.piece.NumberEditorState
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.PolyrhythmCircle
import com.vsevolodganin.clicktrack.ui.piece.ResetButton
import com.vsevolodganin.clicktrack.ui.piece.TempoControl
import com.vsevolodganin.clicktrack.ui.piece.TempoControlSize
import com.vsevolodganin.clicktrack.ui.piece.finishNumberEditingOnOutsideTouch
import com.vsevolodganin.clicktrack.ui.piece.keepInViewWhileEditing
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
fun PolyrhythmsScreenView(viewModel: PolyrhythmsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val editorStates = remember { PolyrhythmsEditorStates() }

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.polyrhythms_screen_title)) },
                actions = {
                    ResetButton(
                        onClick = viewModel::onReset,
                        enabled = state?.canReset == true,
                        description = stringResource(Res.string.polyrhythms_reset),
                    )
                },
            )
        },
        modifier = modifier
            .imePadding()
            .finishNumberEditingOnOutsideTouch(editorStates.layer1, editorStates.layer2, editorStates.tempo),
    ) { paddingValues ->
        val loadedState = state ?: return@Scaffold
        val contentModifier = Modifier.fillMaxSize().padding(paddingValues)
        if (isSystemInLandscape()) {
            LandscapeContent(viewModel, loadedState, editorStates, contentModifier)
        } else {
            PortraitContent(viewModel, loadedState, editorStates, contentModifier)
        }
    }
}

private class PolyrhythmsEditorStates {
    val layer1 = NumberEditorState()
    val layer2 = NumberEditorState()
    val tempo = NumberEditorState()
}

@Composable
private fun PortraitContent(
    viewModel: PolyrhythmsViewModel,
    state: PolyrhythmsState,
    editorStates: PolyrhythmsEditorStates,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier = modifier) {
        val contentHeight = maxOf(maxHeight, MIN_PORTRAIT_CONTENT_HEIGHT)
        Column(
            modifier = Modifier
                .verticalScroll(scrollState)
                .height(contentHeight)
                .padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceAround,
        ) {
            Layers(viewModel, state.twoLayerPolyrhythm, editorStates, scrollState)
            Circle(
                state = state,
                onTogglePlay = viewModel::onTogglePlay,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(vertical = 16.dp)
                    .sizeIn(maxWidth = 320.dp, maxHeight = 320.dp),
            )
            Tempo(viewModel, state.twoLayerPolyrhythm, editorStates.tempo, Modifier.keepInViewWhileEditing(editorStates.tempo, scrollState))
        }
    }
}

@Composable
private fun LandscapeContent(
    viewModel: PolyrhythmsViewModel,
    state: PolyrhythmsState,
    editorStates: PolyrhythmsEditorStates,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Layers(viewModel, state.twoLayerPolyrhythm, editorStates, scrollState)
            Tempo(viewModel, state.twoLayerPolyrhythm, editorStates.tempo, Modifier.keepInViewWhileEditing(editorStates.tempo, scrollState))
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Circle(
                state = state,
                onTogglePlay = viewModel::onTogglePlay,
                modifier = Modifier.sizeIn(maxWidth = 320.dp, maxHeight = 320.dp),
            )
        }
    }
}

@Composable
private fun Layers(
    viewModel: PolyrhythmsViewModel,
    polyrhythm: TwoLayerPolyrhythm,
    editorStates: PolyrhythmsEditorStates,
    scrollState: ScrollState,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val buttonSize = if (maxWidth < NARROW_LAYERS_WIDTH) 44.dp else 56.dp

        Row {
            LayerControl(
                value = polyrhythm.layer1,
                onValueChange = viewModel::onLayer1Change,
                color = MaterialTheme.colorScheme.primary,
                decreaseDescription = stringResource(Res.string.polyrhythms_fewer_outer_beats),
                increaseDescription = stringResource(Res.string.polyrhythms_more_outer_beats),
                editorState = editorStates.layer1,
                buttonSize = buttonSize,
                modifier = Modifier
                    .weight(1f)
                    .keepInViewWhileEditing(editorStates.layer1, scrollState),
            )
            Box(modifier = Modifier.height(with(LocalDensity.current) { LAYER_NUMBER_SIZE.toDp() }), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(Res.string.polyrhythms_against),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LayerControl(
                value = polyrhythm.layer2,
                onValueChange = viewModel::onLayer2Change,
                color = MaterialTheme.colorScheme.onSurface,
                decreaseDescription = stringResource(Res.string.polyrhythms_fewer_inner_beats),
                increaseDescription = stringResource(Res.string.polyrhythms_more_inner_beats),
                editorState = editorStates.layer2,
                buttonSize = buttonSize,
                modifier = Modifier
                    .weight(1f)
                    .keepInViewWhileEditing(editorStates.layer2, scrollState),
            )
        }
    }
}

@Composable
private fun LayerControl(
    value: Int,
    onValueChange: (Int) -> Unit,
    color: Color,
    decreaseDescription: String,
    increaseDescription: String,
    editorState: NumberEditorState,
    buttonSize: Dp,
    modifier: Modifier = Modifier,
) {
    val range = TwoLayerPolyrhythm.VALID_LAYER_RANGE

    NumberControl(
        text = value.toString(),
        onNumberSet = onValueChange,
        onDecrease = { onValueChange(value - 1) },
        onIncrease = { onValueChange(value + 1) },
        decreaseDescription = decreaseDescription,
        increaseDescription = increaseDescription,
        editDescription = stringResource(Res.string.general_type_number),
        editorState = editorState,
        textStyle = MaterialTheme.typography.displayLarge.copy(
            color = color,
            fontSize = LAYER_NUMBER_SIZE,
            lineHeight = LAYER_NUMBER_SIZE,
        ),
        canDecrease = value > range.first,
        canIncrease = value < range.last,
        buttonSize = buttonSize,
        spacing = 8.dp,
        isNumberOnTop = true,
        modifier = modifier,
    )
}

@Composable
private fun Tempo(
    viewModel: PolyrhythmsViewModel,
    polyrhythm: TwoLayerPolyrhythm,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    TempoControl(
        bpm = polyrhythm.bpm,
        onBpmChange = { viewModel.onBpmChange(polyrhythm.bpm + it) },
        onBpmSet = viewModel::onBpmChange,
        editorState = editorState,
        size = TempoControlSize.MEDIUM,
        modifier = modifier,
    )
}

@Composable
private fun Circle(state: PolyrhythmsState, onTogglePlay: () -> Unit, modifier: Modifier = Modifier) {
    val polyrhythm = state.twoLayerPolyrhythm
    val phase = playPhase(progress = state.playableProgress, totalDuration = polyrhythm.durationInTime)

    PolyrhythmCircle(
        outerDotNumber = polyrhythm.layer1,
        innerDotNumber = polyrhythm.layer2,
        phase = { phase.value },
        description = stringResource(Res.string.polyrhythms_description, polyrhythm.layer1, polyrhythm.layer2),
        modifier = modifier,
    ) {
        val description = stringResource(if (state.isPlaying) Res.string.general_stop else Res.string.general_play)
        FloatingActionButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .size(96.dp)
                .semantics { contentDescription = description },
            shape = CircleShape,
        ) {
            PlayStopIcon(isPlaying = state.isPlaying, modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
private fun playPhase(progress: PlayProgress?, totalDuration: Duration): State<Float?> {
    fun currentPhase() = progress?.let { (it.realPosition / totalDuration).mod(1.0).toFloat() }
    val phase = remember(progress, totalDuration) { mutableStateOf(currentPhase()) }

    LaunchedEffect(progress, totalDuration) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            phase.value = currentPhase()
        }
    }

    return phase
}

private val LAYER_NUMBER_SIZE = 72.sp
private val NARROW_LAYERS_WIDTH = 320.dp
private val MIN_PORTRAIT_CONTENT_HEIGHT = 440.dp

@Preview
@Composable
fun PolyrhythmsScreenPreview() = ClickTrackTheme {
    PolyrhythmsScreenView(
        viewModel = object : PolyrhythmsViewModel {
            override val state: StateFlow<PolyrhythmsState?> = MutableStateFlow(
                PolyrhythmsState(
                    twoLayerPolyrhythm = TwoLayerPolyrhythm(
                        bpm = 120.bpm,
                        layer1 = 3,
                        layer2 = 2,
                    ),
                    isPlaying = true,
                    playableProgress = PlayProgress(100.milliseconds, isPaused = true),
                    canReset = true,
                ),
            )

            override fun onBackClick() = Unit

            override fun onTogglePlay() = Unit

            override fun onBpmChange(bpm: BeatsPerMinute) = Unit

            override fun onLayer1Change(value: Int) = Unit

            override fun onLayer2Change(value: Int) = Unit

            override fun onReset() = Unit
        },
    )
}
