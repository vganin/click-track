package com.vsevolodganin.clicktrack.export

import clicktrack.multiplatform.generated.resources.export_failed
import clicktrack.multiplatform.generated.resources.export_failed_storage
import clicktrack.multiplatform.generated.resources.export_failed_unknown
import clicktrack.multiplatform.generated.resources.export_finished
import clicktrack.multiplatform.generated.resources.export_notification_finished
import com.vsevolodganin.clicktrack.utils.MultiplatformRes
import com.vsevolodganin.clicktrack.utils.string
import com.vsevolodganin.clicktrack.utils.time.toClockString
import org.jetbrains.compose.resources.getString

class ExportResultText(val title: String, val details: String)

suspend fun exportResultText(state: ExportState): ExportResultText? = when (state) {
    is ExportState.InProgress, is ExportState.Missing -> null
    is ExportState.Finished -> ExportResultText(
        title = getString(MultiplatformRes.string.export_finished, state.clickTrack.name),
        details = getString(
            MultiplatformRes.string.export_notification_finished,
            state.clickTrack.durationInTime.toClockString(),
            state.fileSize,
        ),
    )
    is ExportState.Failed -> ExportResultText(
        title = getString(MultiplatformRes.string.export_failed, state.clickTrack.name),
        details = getString(
            when (state.reason) {
                ExportFailureReason.NOT_ENOUGH_STORAGE -> MultiplatformRes.string.export_failed_storage
                ExportFailureReason.UNKNOWN -> MultiplatformRes.string.export_failed_unknown
            },
        ),
    )
}
