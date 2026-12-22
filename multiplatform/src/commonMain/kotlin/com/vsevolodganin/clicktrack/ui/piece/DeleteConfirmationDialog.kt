package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.delete_confirmation
import clicktrack.multiplatform.generated.resources.delete_confirmation_action
import clicktrack.multiplatform.generated.resources.general_cancel
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun DeleteConfirmationDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
            ) {
                Text(stringResource(Res.string.delete_confirmation_action))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
            ) {
                Text(stringResource(Res.string.general_cancel))
            }
        },
    )
}

@Preview
@Composable
fun DeleteConfirmationDialogPreview() = ClickTrackTheme {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DeleteConfirmationDialog(
            title = stringResource(Res.string.delete_confirmation, "Good click track"),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
