package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_item_description
import clicktrack.multiplatform.generated.resources.cue_count
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.time.toClockString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClickTrackPlayButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(if (isPlaying) Res.string.general_pause else Res.string.general_play)

    FilledIconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = description },
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isPlaying) colors.primary else colors.controlContainer,
            contentColor = if (isPlaying) colors.onPrimary else colors.onSurface,
        ),
    ) {
        PlayPauseIcon(isPlaying)
    }
}

@Composable
fun ClickTrack.description(): String {
    val tempos = cues.map { (it.bpm + tempoOffset).value }
    val slowest = tempos.minOrNull() ?: 0
    val fastest = tempos.maxOrNull() ?: 0
    return stringResource(
        Res.string.click_track_list_item_description,
        durationInTime.toClockString(),
        if (slowest == fastest) "$slowest" else "$slowest–$fastest",
        pluralStringResource(Res.plurals.cue_count, cues.size, cues.size),
    )
}
