package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun RepeatingIconButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    repeats: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.controlContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    size: Dp = 56.dp,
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
        modifier = modifier.size(size),
        content = content,
    )
}

private val REPEAT_INITIAL_DELAY = 400.milliseconds
private val REPEAT_INTERVAL = 60.milliseconds
