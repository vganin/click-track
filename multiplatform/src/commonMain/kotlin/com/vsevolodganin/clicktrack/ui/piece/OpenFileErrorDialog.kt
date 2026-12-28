package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.general_ok
import clicktrack.multiplatform.generated.resources.open_file_error_mistake
import clicktrack.multiplatform.generated.resources.open_file_error_no_click_tracks
import clicktrack.multiplatform.generated.resources.open_file_error_not_json
import clicktrack.multiplatform.generated.resources.open_file_error_not_supported
import clicktrack.multiplatform.generated.resources.open_file_error_title
import clicktrack.multiplatform.generated.resources.open_file_error_too_large
import clicktrack.multiplatform.generated.resources.open_file_error_too_many_click_tracks
import clicktrack.multiplatform.generated.resources.open_file_error_unreadable
import clicktrack.multiplatform.generated.resources.open_file_error_wrong_length
import clicktrack.multiplatform.generated.resources.open_file_error_wrong_size
import clicktrack.multiplatform.generated.resources.open_file_error_wrong_tempo
import clicktrack.multiplatform.generated.resources.open_file_error_wrong_time_signature
import com.vsevolodganin.clicktrack.share.ClickTrackFileError
import com.vsevolodganin.clicktrack.share.WrongValue
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun OpenFileErrorDialog(error: ClickTrackFileError, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.open_file_error_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(error.message())
                error.details()?.let {
                    SelectionContainer {
                        Text(text = it, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(Res.string.general_ok))
            }
        },
    )
}

@Composable
private fun ClickTrackFileError.message(): String = when (this) {
    ClickTrackFileError.Unreadable -> stringResource(Res.string.open_file_error_unreadable)
    ClickTrackFileError.TooLarge -> stringResource(Res.string.open_file_error_too_large)
    is ClickTrackFileError.NotJson -> stringResource(Res.string.open_file_error_not_json)
    ClickTrackFileError.NoClickTracks -> stringResource(Res.string.open_file_error_no_click_tracks)
    ClickTrackFileError.TooManyClickTracks -> stringResource(Res.string.open_file_error_too_many_click_tracks)
    is ClickTrackFileError.NotSupported -> stringResource(Res.string.open_file_error_not_supported)
    is ClickTrackFileError.InvalidClickTrack -> stringResource(value.message(), name)
    is ClickTrackFileError.Mistake -> stringResource(Res.string.open_file_error_mistake)
}

private fun WrongValue.message() = when (this) {
    WrongValue.TEMPO -> Res.string.open_file_error_wrong_tempo
    WrongValue.TIME_SIGNATURE -> Res.string.open_file_error_wrong_time_signature
    WrongValue.LENGTH -> Res.string.open_file_error_wrong_length
    WrongValue.SIZE -> Res.string.open_file_error_wrong_size
}

private fun ClickTrackFileError.details(): String? = when (this) {
    is ClickTrackFileError.NotJson -> details
    is ClickTrackFileError.NotSupported -> details
    is ClickTrackFileError.Mistake -> details
    else -> null
}

@Preview
@Composable
fun OpenFileErrorDialogPreview() = ClickTrackTheme {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        OpenFileErrorDialog(
            error = ClickTrackFileError.NotSupported("Encountered an unknown key 'color' at path: $.clickTracks[0].cues[2]"),
            onDismiss = {},
        )
    }
}

@Preview
@Composable
fun WrongValueInFileDialogPreview() = ClickTrackTheme {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        OpenFileErrorDialog(error = ClickTrackFileError.InvalidClickTrack("Example", WrongValue.TEMPO), onDismiss = {})
    }
}
