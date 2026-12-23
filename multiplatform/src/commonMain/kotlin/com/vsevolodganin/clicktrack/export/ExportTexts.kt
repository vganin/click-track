package com.vsevolodganin.clicktrack.export

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource

data class ExportTexts(
    val finishedMessage: StringResource,
    val missing: StringResource,
    val showInFiles: StringResource,
)

expect val exportTexts: ExportTexts

@Composable
expect fun exportFinishedHint(): String
