package com.vsevolodganin.clicktrack.ui.piece.soundlibrary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.sound_library_preview_loop
import clicktrack.multiplatform.generated.resources.sound_library_stop_preview
import clicktrack.multiplatform.generated.resources.sound_library_untitled
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.soundlibrary.UserSoundsItem
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import org.jetbrains.compose.resources.stringResource

@Composable
fun UserSoundsItem.displayName(): String = name.ifBlank { fallbackName ?: stringResource(Res.string.sound_library_untitled) }

@Composable
fun PreviewButton(isPlaying: Boolean, soundName: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(
        if (isPlaying) Res.string.sound_library_stop_preview else Res.string.sound_library_preview_loop,
        soundName,
    )
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier
            .size(44.dp)
            .semantics { contentDescription = description },
    ) {
        PlayStopIcon(isPlaying = isPlaying, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SlotLabel(type: ClickSoundType, text: String, hasError: Boolean, modifier: Modifier = Modifier) {
    val color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlotGlyph(type = type, color = color)
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
fun SlotGlyph(type: ClickSoundType, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(8.dp)) {
        val radius = size.minDimension / 2
        when (type) {
            ClickSoundType.STRONG -> drawCircle(color = color, radius = radius, center = Offset(size.width / 2, size.height / 2))
            ClickSoundType.WEAK -> {
                val strokeWidth = 1.5.dp.toPx()
                drawCircle(
                    color = color,
                    radius = radius - strokeWidth / 2,
                    center = Offset(size.width / 2, size.height / 2),
                    style = Stroke(width = strokeWidth),
                )
            }
        }
    }
}

@Composable
fun slotColor(type: ClickSoundType): Color = when (type) {
    ClickSoundType.STRONG -> MaterialTheme.colorScheme.primary
    ClickSoundType.WEAK -> MaterialTheme.colorScheme.onSurfaceVariant
}
