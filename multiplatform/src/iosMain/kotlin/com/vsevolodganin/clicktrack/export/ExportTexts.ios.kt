package com.vsevolodganin.clicktrack.export

import androidx.compose.runtime.Composable
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.export_finished_hint
import clicktrack.multiplatform.generated.resources.export_finished_message
import clicktrack.multiplatform.generated.resources.export_missing
import clicktrack.multiplatform.generated.resources.export_show_in_files
import org.jetbrains.compose.resources.stringResource

actual val exportTexts = ExportTexts(
    finishedMessage = Res.string.export_finished_message,
    missing = Res.string.export_missing,
    showInFiles = Res.string.export_show_in_files,
)

@Composable
actual fun exportFinishedHint(): String = stringResource(Res.string.export_finished_hint)
