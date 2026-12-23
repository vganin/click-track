package com.vsevolodganin.clicktrack.export

import androidx.compose.runtime.Composable
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.export_finished
import clicktrack.multiplatform.generated.resources.export_finished_hint_folder
import clicktrack.multiplatform.generated.resources.export_missing_folder
import clicktrack.multiplatform.generated.resources.export_open_folder
import com.vsevolodganin.clicktrack.common.audioFolder
import org.jetbrains.compose.resources.stringResource

actual val exportTexts = ExportTexts(
    finishedMessage = Res.string.export_finished,
    missing = Res.string.export_missing_folder,
    showInFiles = Res.string.export_open_folder,
)

@Composable
actual fun exportFinishedHint(): String = stringResource(Res.string.export_finished_hint_folder, audioFolder)
