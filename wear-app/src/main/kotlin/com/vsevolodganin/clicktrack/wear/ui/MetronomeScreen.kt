package com.vsevolodganin.clicktrack.wear.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonColors
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextButton
import androidx.wear.compose.material3.TextButtonDefaults
import com.vsevolodganin.clicktrack.metronome.tempoMarking
import com.vsevolodganin.clicktrack.multiplatform.R as SharedR
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.WearMetronomeState

@Composable
fun MetronomeScreen(
    state: WearMetronomeState,
    onTempoChange: (difference: Int) -> Unit,
    onTap: () -> Unit,
    onTogglePlay: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    ScreenScaffold(timeText = {}) {
        DialBox(modifier = Modifier.tempoRotary(areTicksOn = !state.isPlaying, onTempoChange = onTempoChange)) { unit ->
            BeatRing(
                playback = state.playback,
                beatCount = state.beatCount,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp),
            )
            TempoReadout(state, unit)
            RoundButton(
                icon = R.drawable.ic_minus,
                description = stringResource(R.string.wear_tempo_decrease),
                size = unit * 40,
                onClick = { onTempoChange(-1) },
                modifier = Modifier.offset(x = unit * -60, y = unit * -16),
            )
            RoundButton(
                icon = R.drawable.ic_plus,
                description = stringResource(R.string.wear_tempo_increase),
                size = unit * 40,
                onClick = { onTempoChange(1) },
                modifier = Modifier.offset(x = unit * 60, y = unit * -16),
            )
            TapButton(unit, onTap, Modifier.offset(x = unit * -49, y = unit * 36))
            RoundButton(
                icon = if (state.isPlaying) SharedR.drawable.ic_notification_stop else SharedR.drawable.ic_notification_play,
                description = stringResource(if (state.isPlaying) R.string.wear_stop else R.string.wear_play),
                size = unit * 54,
                onClick = onTogglePlay,
                modifier = Modifier.offset(y = unit * 49),
                colors = IconButtonDefaults.filledIconButtonColors(),
            )
            RoundButton(
                icon = R.drawable.ic_settings,
                description = stringResource(R.string.wear_settings),
                size = unit * 40,
                onClick = onSettingsClick,
                modifier = Modifier.offset(x = unit * 49, y = unit * 36),
            )
        }
    }
}

@Composable
fun AmbientScreen(state: WearMetronomeState) {
    DialBox { unit ->
        Text(
            text = state.bpm.value.toString(),
            fontSize = unit.text(48),
            fontWeight = FontWeight.Light,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.wear_bpm),
            modifier = Modifier.offset(y = unit * 34),
            fontSize = unit.text(13),
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Composable
private fun DialBox(modifier: Modifier = Modifier, content: @Composable (unit: Dp) -> Unit) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val diameter = minOf(maxWidth, maxHeight)
        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center,
        ) {
            content(diameter / DIAMETER_IN_UNITS)
        }
    }
}

@Composable
private fun TempoReadout(state: WearMetronomeState, unit: Dp) {
    val description = stringResource(R.string.wear_tempo, state.bpm.value)
    Text(
        text = state.bpm.tempoMarking.displayName,
        modifier = Modifier.offset(y = unit * -54),
        fontSize = unit.text(14),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
    Text(
        text = state.bpm.value.toString(),
        modifier = Modifier
            .offset(y = unit * -20)
            .semantics { contentDescription = description },
        fontSize = unit.text(42),
        fontWeight = FontWeight.Medium,
        maxLines = 1,
    )
    Text(
        text = stringResource(R.string.wear_bpm),
        modifier = Modifier.offset(y = unit * 10),
        fontSize = unit.text(12),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun TapButton(unit: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.wear_tap_description)
    TextButton(
        onClick = onClick,
        modifier = modifier
            .size(unit * 40)
            .semantics { contentDescription = description },
        colors = TextButtonDefaults.filledTonalTextButtonColors(),
    ) {
        Text(
            text = stringResource(R.string.wear_tap),
            fontSize = unit.text(13),
            maxLines = 1,
        )
    }
}

@Composable
private fun RoundButton(
    @DrawableRes icon: Int,
    description: String,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: IconButtonColors = tonalIconButtonColors(),
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(size),
        colors = colors,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

@Composable
internal fun tonalIconButtonColors(): IconButtonColors =
    IconButtonDefaults.filledTonalIconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)

@Composable
private fun Modifier.tempoRotary(areTicksOn: Boolean, onTempoChange: (difference: Int) -> Unit): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val steps = remember(context, density) {
        RotarySteps(
            isLowResolution = context.packageManager.hasSystemFeature("android.hardware.rotaryencoder.lowres"),
            pixelsPerStep = with(density) { ROTARY_STEP.toPx() },
        )
    }
    return this
        .onRotaryScrollEvent { event ->
            val difference = steps.add(event.verticalScrollPixels)
            if (difference != 0) {
                onTempoChange(difference)
                if (areTicksOn) hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            true
        }
        .requestFocusOnHierarchyActive()
        .focusable()
}

@Composable
private fun Dp.text(units: Int): TextUnit = with(LocalDensity.current) { (this@text * units).toSp() }

private const val DIAMETER_IN_UNITS = 192
private val ROTARY_STEP = 12.dp
