package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.export_again
import clicktrack.multiplatform.generated.resources.export_failed
import clicktrack.multiplatform.generated.resources.export_share
import clicktrack.multiplatform.generated.resources.export_try_again
import clicktrack.multiplatform.generated.resources.exports_not_opened
import clicktrack.multiplatform.generated.resources.exports_not_opened_text
import com.vsevolodganin.clicktrack.export.ExportMessage
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.export.exportTexts
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString

@Composable
fun ExportMessages(inAppExport: InAppExport) {
    val hostState = remember { SnackbarHostState() }

    LaunchedEffect(inAppExport) {
        inAppExport.messages.collectLatest { message ->
            when (message) {
                is ExportMessage.Result -> hostState.show(message, inAppExport)
                is ExportMessage.FolderNotOpened -> hostState.showSnackbar(
                    message = getString(Res.string.exports_not_opened) + ". " + getString(Res.string.exports_not_opened_text, message.path),
                    duration = SnackbarDuration.Long,
                )
            }
        }
    }

    SnackbarHost(hostState)
}

private suspend fun SnackbarHostState.show(result: ExportMessage.Result, inAppExport: InAppExport) {
    val (id, state) = result
    val name = state.clickTrack.name
    val (message, action) = when (state) {
        is ExportState.InProgress -> return
        is ExportState.Finished -> getString(exportTexts.finishedMessage, name) to getString(Res.string.export_share)
        is ExportState.Missing -> getString(exportTexts.missing, name) to getString(Res.string.export_again)
        is ExportState.Failed -> getString(Res.string.export_failed, name) to getString(Res.string.export_try_again)
    }
    if (showSnackbar(message = message, actionLabel = action, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
        if (state is ExportState.Finished) inAppExport.share(id) else inAppExport.start(id)
    }
}
