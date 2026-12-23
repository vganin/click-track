package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.export_again
import clicktrack.multiplatform.generated.resources.export_close
import clicktrack.multiplatform.generated.resources.export_failed
import clicktrack.multiplatform.generated.resources.export_failed_storage
import clicktrack.multiplatform.generated.resources.export_failed_unknown
import clicktrack.multiplatform.generated.resources.export_finished
import clicktrack.multiplatform.generated.resources.export_finished_hint
import clicktrack.multiplatform.generated.resources.export_finished_text
import clicktrack.multiplatform.generated.resources.export_in_progress
import clicktrack.multiplatform.generated.resources.export_in_progress_hint
import clicktrack.multiplatform.generated.resources.export_in_progress_text
import clicktrack.multiplatform.generated.resources.export_listen
import clicktrack.multiplatform.generated.resources.export_missing
import clicktrack.multiplatform.generated.resources.export_missing_text
import clicktrack.multiplatform.generated.resources.export_share
import clicktrack.multiplatform.generated.resources.export_show_in_files
import clicktrack.multiplatform.generated.resources.export_try_again
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_stop
import com.vsevolodganin.clicktrack.export.ExportFailureReason
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.time.toClockString
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExportSheetContent(inAppExport: InAppExport, clickTrack: ClickTrackWithDatabaseId, onDismiss: () -> Unit) {
    val states by inAppExport.states.collectAsState()

    ExportSheetContent(
        state = states[clickTrack.id] ?: ExportState.InProgress(clickTrack.value, progress = 0f),
        onCancel = {
            inAppExport.cancel(clickTrack.id)
            onDismiss()
        },
        onListenToggle = { inAppExport.toggleListening(clickTrack.id) },
        onShowInFiles = inAppExport::showInFiles,
        onShare = { inAppExport.share(clickTrack.id) },
        onRetry = { inAppExport.start(clickTrack.id) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun ExportSheetContent(
    state: ExportState,
    onCancel: () -> Unit,
    onListenToggle: () -> Unit,
    onShowInFiles: () -> Unit,
    onShare: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        when (state) {
            is ExportState.InProgress -> InProgress(state, onCancel)
            is ExportState.Finished -> Finished(state, onListenToggle, onShowInFiles, onShare)
            is ExportState.Missing -> Missing(state, onRetry, onDismiss)
            is ExportState.Failed -> Failed(state, onRetry, onDismiss)
        }
    }
}

@Composable
private fun InProgress(state: ExportState.InProgress, onCancel: () -> Unit) {
    val progress by animateFloatAsState(state.progress)

    Header(
        title = stringResource(Res.string.export_in_progress, state.clickTrack.name),
        text = stringResource(Res.string.export_in_progress_text, state.clickTrack.durationInTime.toClockString()),
    )
    Text(
        text = "${(state.progress * 100).roundToInt().coerceIn(0, 100)}%",
        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
    )
    ExportStrip(state, filledFraction = progress)
    Details(stringResource(Res.string.export_in_progress_hint))
    SecondaryButton(stringResource(Res.string.general_cancel), onCancel, Modifier.fillMaxWidth())
}

@Composable
private fun Finished(state: ExportState.Finished, onListenToggle: () -> Unit, onShowInFiles: () -> Unit, onShare: () -> Unit) {
    Column {
        Title(stringResource(Res.string.export_finished, state.clickTrack.name))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Details(
                text = stringResource(
                    Res.string.export_finished_text,
                    state.clickTrack.durationInTime.toClockString(),
                    state.fileSize,
                ),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onListenToggle, shape = MaterialTheme.shapes.medium, colors = secondaryButtonColors()) {
                Icon(
                    imageVector = if (state.isListening) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (state.isListening) Res.string.general_stop else Res.string.export_listen))
            }
        }
    }
    ExportStrip(state, filledFraction = 1f)
    Details(stringResource(Res.string.export_finished_hint))
    ButtonRow {
        SecondaryButton(stringResource(Res.string.export_show_in_files), onShowInFiles, Modifier.weight(1f))
        PrimaryButton(stringResource(Res.string.export_share), onShare, Modifier.weight(1f))
    }
}

@Composable
private fun Missing(state: ExportState.Missing, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Header(
        title = stringResource(Res.string.export_missing, state.clickTrack.name),
        text = stringResource(Res.string.export_missing_text),
    )
    ButtonRow {
        SecondaryButton(stringResource(Res.string.export_close), onDismiss, Modifier.weight(1f))
        PrimaryButton(stringResource(Res.string.export_again), onRetry, Modifier.weight(1f))
    }
}

@Composable
private fun Failed(state: ExportState.Failed, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Header(
        title = stringResource(Res.string.export_failed, state.clickTrack.name),
        text = stringResource(
            when (state.reason) {
                ExportFailureReason.NOT_ENOUGH_STORAGE -> Res.string.export_failed_storage
                ExportFailureReason.UNKNOWN -> Res.string.export_failed_unknown
            },
        ),
    )
    ButtonRow {
        SecondaryButton(stringResource(Res.string.export_close), onDismiss, Modifier.weight(1f))
        PrimaryButton(stringResource(Res.string.export_try_again), onRetry, Modifier.weight(1f))
    }
}

@Composable
private fun Header(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Title(title)
        Details(text)
    }
}

@Composable
private fun Title(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Details(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ExportStrip(state: ExportState, filledFraction: Float) {
    CueStrip(
        clickTrack = state.clickTrack,
        modifier = Modifier.fillMaxWidth().height(48.dp),
        filledFraction = filledFraction,
    )
}

@Composable
private fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = BUTTON_HEIGHT), shape = MaterialTheme.shapes.medium) {
        Text(text)
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = BUTTON_HEIGHT),
        shape = MaterialTheme.shapes.medium,
        colors = secondaryButtonColors(),
    ) {
        Text(text)
    }
}

@Composable
private fun secondaryButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.controlContainer,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

private val BUTTON_HEIGHT = 48.dp

@Composable
private fun ExportSheetPreview(state: ExportState) = ClickTrackTheme {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(20.dp)) {
        ExportSheetContent(
            state = state,
            onCancel = {},
            onListenToggle = {},
            onShowInFiles = {},
            onShare = {},
            onRetry = {},
            onDismiss = {},
        )
    }
}

@Preview
@Composable
fun ExportSheetInProgressPreview() = ExportSheetPreview(ExportState.InProgress(PREVIEW_CLICK_TRACK_1.value, progress = 0.42f))

@Preview
@Composable
fun ExportSheetFinishedPreview() = ExportSheetPreview(
    ExportState.Finished(PREVIEW_CLICK_TRACK_1.value, fileName = "Song.m4a", fileSize = "1.6 MB", isListening = false),
)

@Preview
@Composable
fun ExportSheetMissingPreview() = ExportSheetPreview(ExportState.Missing(PREVIEW_CLICK_TRACK_1.value))

@Preview
@Composable
fun ExportSheetFailedPreview() = ExportSheetPreview(
    ExportState.Failed(PREVIEW_CLICK_TRACK_1.value, ExportFailureReason.NOT_ENOUGH_STORAGE),
)
