package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.metronome_subdivision
import clicktrack.multiplatform.generated.resources.metronome_time_signature
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MeterSettings(
    timeSignature: TimeSignature,
    pattern: NotePattern,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onSubdivisionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isTimeSignatureDialogOpened by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SettingTile(
            label = stringResource(Res.string.metronome_time_signature),
            onClick = { isTimeSignatureDialogOpened = true },
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Text(
                text = "${timeSignature.noteCount}/${timeSignature.noteValue}",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        SettingTile(
            label = stringResource(Res.string.metronome_subdivision),
            onClick = onSubdivisionClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            val icon = subdivisionIcon(pattern, timeSignature)
            if (icon != null) {
                Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(width = 96.dp, height = 36.dp))
            } else {
                Icon(imageVector = Icons.Default.MusicNote, contentDescription = null)
            }
        }
    }

    if (isTimeSignatureDialogOpened) {
        TimeSignatureEditDialog(
            value = timeSignature,
            onValueChange = onTimeSignatureChange,
            onDismissRequest = { isTimeSignatureDialogOpened = false },
        )
    }
}

@Composable
fun SettingTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 76.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .heightIn(min = 36.dp),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    MeterSettings(
        timeSignature = TimeSignature(4, 4),
        pattern = NotePattern.TRIPLET_X2,
        onTimeSignatureChange = {},
        onSubdivisionClick = {},
    )
}
