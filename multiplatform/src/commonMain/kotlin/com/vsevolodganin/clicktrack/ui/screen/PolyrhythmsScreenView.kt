package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.polyrhythms_inner_decrease
import clicktrack.multiplatform.generated.resources.polyrhythms_inner_increase
import clicktrack.multiplatform.generated.resources.polyrhythms_outer_decrease
import clicktrack.multiplatform.generated.resources.polyrhythms_outer_increase
import clicktrack.multiplatform.generated.resources.polyrhythms_ratio_caption
import clicktrack.multiplatform.generated.resources.polyrhythms_screen_title
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsState
import com.vsevolodganin.clicktrack.polyrhythm.PolyrhythmsViewModel
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.MorphingGlyph
import com.vsevolodganin.clicktrack.ui.piece.MorphingGlyphIcon
import com.vsevolodganin.clicktrack.ui.piece.PlayStopButton
import com.vsevolodganin.clicktrack.ui.piece.PolyrhythmCircle
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.AnimatableFloat
import com.vsevolodganin.clicktrack.utils.compose.FULL_ANGLE_DEGREES
import com.vsevolodganin.clicktrack.utils.compose.widthByText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PolyrhythmsScreenView(viewModel: PolyrhythmsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.polyrhythms_screen_title)) },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            state = state ?: return@Scaffold,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

private class LayerColors(val outer: Color, val inner: Color, val progress: Color)

@Composable
private fun layerColors() = LayerColors(
    outer = MaterialTheme.colorScheme.primary,
    inner = MaterialTheme.colorScheme.onSurface,
    progress = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Content(
    viewModel: PolyrhythmsViewModel,
    state: PolyrhythmsState,
    modifier: Modifier = Modifier,
) {
    val colors = layerColors()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            LandscapeContent(viewModel = viewModel, state = state, colors = colors)
        } else {
            PortraitContent(viewModel = viewModel, state = state, colors = colors)
        }
    }
}

@Composable
private fun PortraitContent(viewModel: PolyrhythmsViewModel, state: PolyrhythmsState, colors: LayerColors) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RatioControl(viewModel = viewModel, polyrhythm = state.twoLayerPolyrhythm, colors = colors)

        Circle(
            state = state,
            colors = colors,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

        PlayStopButton(
            isPlaying = state.isPlaying,
            onToggle = viewModel::onTogglePlay,
        )
    }
}

@Composable
private fun LandscapeContent(viewModel: PolyrhythmsViewModel, state: PolyrhythmsState, colors: LayerColors) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Circle(
            state = state,
            colors = colors,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RatioControl(viewModel = viewModel, polyrhythm = state.twoLayerPolyrhythm, colors = colors)
            Spacer(modifier = Modifier.height(32.dp))
            PlayStopButton(
                isPlaying = state.isPlaying,
                onToggle = viewModel::onTogglePlay,
            )
        }
    }
}

@Composable
private fun RatioControl(
    viewModel: PolyrhythmsViewModel,
    polyrhythm: TwoLayerPolyrhythm,
    colors: LayerColors,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LayerControl(
                value = polyrhythm.layer1,
                color = colors.outer,
                onValueChange = viewModel::onLayer1Change,
                decreaseDescription = Res.string.polyrhythms_outer_decrease,
                increaseDescription = Res.string.polyrhythms_outer_increase,
            )
            Text(
                text = ":",
                style = ratioTextStyle(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LayerControl(
                value = polyrhythm.layer2,
                color = colors.inner,
                onValueChange = viewModel::onLayer2Change,
                decreaseDescription = Res.string.polyrhythms_inner_decrease,
                increaseDescription = Res.string.polyrhythms_inner_increase,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.polyrhythms_ratio_caption, polyrhythm.layer1, polyrhythm.layer2),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ratioTextStyle() = MaterialTheme.typography.displayLarge.copy(
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
    textAlign = TextAlign.Center,
)

@Composable
private fun LayerControl(
    value: Int,
    color: Color,
    onValueChange: (Int) -> Unit,
    decreaseDescription: StringResource,
    increaseDescription: StringResource,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val textStyle = ratioTextStyle()
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInVertically { height -> direction * height } + fadeIn())
                    .togetherWith(slideOutVertically { height -> -direction * height } + fadeOut())
            },
        ) { number ->
            Text(
                text = number.toString(),
                style = textStyle,
                color = color,
                modifier = Modifier.widthByText("88", textStyle),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LayerStepButton(
                glyph = MorphingGlyph.MINUS_TO_CROSS,
                enabled = value > TwoLayerPolyrhythm.LAYER_RANGE.first,
                onClick = { onValueChange(value - 1) },
                contentDescription = stringResource(decreaseDescription),
            )
            LayerStepButton(
                glyph = MorphingGlyph.PLUS_TO_CHECK,
                enabled = value < TwoLayerPolyrhythm.LAYER_RANGE.last,
                onClick = { onValueChange(value + 1) },
                contentDescription = stringResource(increaseDescription),
            )
        }
    }
}

@Composable
private fun LayerStepButton(glyph: MorphingGlyph, enabled: Boolean, onClick: () -> Unit, contentDescription: String) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(48.dp),
    ) {
        MorphingGlyphIcon(glyph = glyph, progress = 0f, contentDescription = contentDescription)
    }
}

@Composable
private fun Circle(state: PolyrhythmsState, colors: LayerColors, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier.padding(CIRCLE_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        PolyrhythmCircleWrapper(
            layer1 = state.twoLayerPolyrhythm.layer1,
            layer2 = state.twoLayerPolyrhythm.layer2,
            progress = state.playableProgress,
            totalDuration = state.twoLayerPolyrhythm.durationInTime,
            colors = colors,
            modifier = Modifier.size(min(maxWidth, maxHeight)),
        )
    }
}

private val CIRCLE_PADDING = 24.dp

@Composable
private fun PolyrhythmCircleWrapper(
    layer1: Int,
    layer2: Int,
    progress: PlayProgress?,
    totalDuration: Duration,
    colors: LayerColors,
    modifier: Modifier,
) {
    val progressAngle = progressAngle(progress, totalDuration)?.asState()

    PolyrhythmCircle(
        outerDotNumber = layer1,
        innerDotNumber = layer2,
        modifier = modifier,
        progressAngle = progressAngle?.value,
        progressVelocity = (FULL_ANGLE_DEGREES / totalDuration.toDouble(DurationUnit.SECONDS)).toFloat(),
        outerColor = colors.outer,
        innerColor = colors.inner,
        progressColor = colors.progress,
    )
}

@Composable
private fun progressAngle(progress: PlayProgress?, totalDuration: Duration): AnimatableFloat? {
    progress ?: return null

    val animatableProgressAngle = remember {
        Animatable(progress.realPosition.toAngle(totalDuration)).apply {
            updateBounds(0f, FULL_ANGLE_DEGREES)
        }
    }

    LaunchedEffect(progress) {
        val progressTimePosition = progress.realPosition
        val progressAnglePosition = progressTimePosition.toAngle(totalDuration)
        val animationDuration = totalDuration - progressTimePosition

        animatableProgressAngle.snapTo(progressAnglePosition)

        if (!progress.isPaused) {
            animatableProgressAngle.animateTo(
                targetValue = FULL_ANGLE_DEGREES,
                animationSpec = tween(
                    durationMillis = animationDuration.coerceAtLeast(Duration.ZERO).inWholeMilliseconds.toInt(),
                    easing = LinearEasing,
                ),
            )
        }
    }

    return animatableProgressAngle
}

private fun Duration.toAngle(totalDuration: Duration): Float {
    return if (totalDuration == Duration.ZERO) {
        0f
    } else {
        (this / totalDuration * FULL_ANGLE_DEGREES).toFloat()
    }
}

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
                ),
            )

            override fun onBackClick() = Unit

            override fun onTogglePlay() = Unit

            override fun onLayer1Change(value: Int) = Unit

            override fun onLayer2Change(value: Int) = Unit
        },
    )
}
