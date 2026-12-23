package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_stop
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
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.PolyrhythmCircle
import com.vsevolodganin.clicktrack.ui.piece.RepeatingIconButton
import com.vsevolodganin.clicktrack.ui.piece.ResetButton
import com.vsevolodganin.clicktrack.ui.piece.TempoControl
import com.vsevolodganin.clicktrack.ui.piece.TempoControlSize
import com.vsevolodganin.clicktrack.ui.piece.TempoEditorState
import com.vsevolodganin.clicktrack.ui.piece.finishTempoEditingOnOutsideTouch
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
    val tempoEditorState = remember { TempoEditorState() }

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
        modifier = modifier.finishTempoEditingOnOutsideTouch(tempoEditorState),
    ) { paddingValues ->
        val loadedState = state ?: return@Scaffold
        val contentModifier = Modifier.fillMaxSize().padding(paddingValues)
        if (isSystemInLandscape()) {
            LandscapeContent(viewModel, loadedState, tempoEditorState, contentModifier)
        } else {
            PortraitContent(viewModel, loadedState, tempoEditorState, contentModifier)
        }
    }
}

@Composable
private fun PortraitContent(
    viewModel: PolyrhythmsViewModel,
    state: PolyrhythmsState,
    tempoEditorState: TempoEditorState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceAround,
    ) {
        Layers(viewModel, state.twoLayerPolyrhythm)
        Circle(
            state = state,
            onTogglePlay = viewModel::onTogglePlay,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(vertical = 16.dp)
                .sizeIn(maxWidth = 320.dp, maxHeight = 320.dp),
        )
        Tempo(viewModel, state.twoLayerPolyrhythm, tempoEditorState)
    }
}

@Composable
private fun LandscapeContent(
    viewModel: PolyrhythmsViewModel,
    state: PolyrhythmsState,
    tempoEditorState: TempoEditorState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Layers(viewModel, state.twoLayerPolyrhythm)
            Tempo(viewModel, state.twoLayerPolyrhythm, tempoEditorState)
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
private fun Layers(viewModel: PolyrhythmsViewModel, polyrhythm: TwoLayerPolyrhythm) {
    Row(modifier = Modifier.fillMaxWidth()) {
        LayerControl(
            value = polyrhythm.layer1,
            onValueChange = viewModel::onLayer1Change,
            color = MaterialTheme.colorScheme.primary,
            decreaseDescription = stringResource(Res.string.polyrhythms_fewer_outer_beats),
            increaseDescription = stringResource(Res.string.polyrhythms_more_outer_beats),
            modifier = Modifier.weight(1f),
        )
        Box(modifier = Modifier.height(LAYER_NUMBER_HEIGHT), contentAlignment = Alignment.Center) {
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
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LayerControl(
    value: Int,
    onValueChange: (Int) -> Unit,
    color: Color,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
) {
    val range = TwoLayerPolyrhythm.VALID_LAYER_RANGE

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.height(LAYER_NUMBER_HEIGHT), contentAlignment = Alignment.Center) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = color,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RepeatingIconButton(onClick = { onValueChange(value - 1) }, enabled = value > range.first) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = decreaseDescription)
            }
            RepeatingIconButton(onClick = { onValueChange(value + 1) }, enabled = value < range.last) {
                Icon(imageVector = Icons.Default.Add, contentDescription = increaseDescription)
            }
        }
    }
}

@Composable
private fun Tempo(viewModel: PolyrhythmsViewModel, polyrhythm: TwoLayerPolyrhythm, editorState: TempoEditorState) {
    TempoControl(
        bpm = polyrhythm.bpm,
        onBpmChange = { viewModel.onBpmChange(polyrhythm.bpm + it) },
        onBpmSet = viewModel::onBpmChange,
        editorState = editorState,
        size = TempoControlSize.MEDIUM,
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

private val LAYER_NUMBER_HEIGHT = 72.dp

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
