package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportWorkLauncherImpl(
    override val inAppExport: InAppExport,
) : ExportWorkLauncher {
    override suspend fun launchExportToAudioFile(clickTrackId: ClickTrackId.Database) = inAppExport.start(clickTrackId)

    override fun stopExportToAudioFile(clickTrackId: ClickTrackId.Database) = inAppExport.cancel(clickTrackId)
}
