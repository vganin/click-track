package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrackId

interface ExportWorkLauncher {
    val inAppExport: InAppExport? get() = null

    suspend fun launchExportToAudioFile(clickTrackId: ClickTrackId.Database)

    fun stopExportToAudioFile(clickTrackId: ClickTrackId.Database)
}
