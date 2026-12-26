package com.vsevolodganin.clicktrack.wear.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.IconButtonColors
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme

@Composable
internal fun DialBox(modifier: Modifier = Modifier, content: @Composable (unit: Dp) -> Unit) {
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
internal fun RoundButton(
    @DrawableRes icon: Int,
    description: String,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: IconButtonColors = tonalIconButtonColors(),
    isEnabled: Boolean = true,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(size),
        enabled = isEnabled,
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
internal fun Modifier.valueRotary(areTicksOn: Boolean, onChange: (difference: Int) -> Unit): Modifier {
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
                onChange(difference)
                if (areTicksOn) hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            true
        }
        .requestFocusOnHierarchyActive()
        .focusable()
}

@Composable
internal fun Dp.text(units: Int): TextUnit = with(LocalDensity.current) { (this@text * units).toSp() }

internal const val DIAMETER_IN_UNITS = 192
private val ROTARY_STEP = 12.dp
