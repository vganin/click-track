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
import clicktrack.multiplatform.generated.resources.export_finished_message
import clicktrack.multiplatform.generated.resources.export_missing
import clicktrack.multiplatform.generated.resources.export_share
import clicktrack.multiplatform.generated.resources.export_try_again
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.export.InAppExport
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString

@Composable
fun ExportMessages(inAppExport: InAppExport) {
    val hostState = remember { SnackbarHostState() }

    LaunchedEffect(inAppExport) {
        inAppExport.messages.collectLatest { (id, state) ->
            val name = state.clickTrack.name
            val (message, action) = when (state) {
                is ExportState.InProgress -> return@collectLatest
                is ExportState.Finished -> getString(Res.string.export_finished_message, name) to getString(Res.string.export_share)
                is ExportState.Missing -> getString(Res.string.export_missing, name) to getString(Res.string.export_again)
                is ExportState.Failed -> getString(Res.string.export_failed, name) to getString(Res.string.export_try_again)
            }
            val result = hostState.showSnackbar(message = message, actionLabel = action, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                if (state is ExportState.Finished) inAppExport.share(id) else inAppExport.start(id)
            }
        }
    }

    SnackbarHost(hostState)
}
