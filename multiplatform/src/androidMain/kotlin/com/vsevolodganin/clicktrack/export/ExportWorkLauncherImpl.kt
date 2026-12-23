package com.vsevolodganin.clicktrack.export

import android.Manifest
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.utils.android.PermissionsHelper
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportWorkLauncherImpl(
    private val workManager: WorkManager,
    private val permissionsHelper: PermissionsHelper,
) : ExportWorkLauncher {
    override suspend fun launchExportToAudioFile(clickTrackId: ClickTrackId.Database) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && !requestStoragePermission()) {
            return
        }

        workManager.enqueueExport(clickTrackId)
    }

    override fun stopExportToAudioFile(clickTrackId: ClickTrackId.Database) {
        workManager.cancelUniqueWork(clickTrackId.toUniqueWorkName())
    }

    private suspend fun requestStoragePermission(): Boolean {
        return withContext(Dispatchers.Main) {
            permissionsHelper.requestPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)!!
        }
    }
}

fun WorkManager.enqueueExport(clickTrackId: ClickTrackId.Database) {
    enqueueUniqueWork(clickTrackId.toUniqueWorkName(), ExistingWorkPolicy.REPLACE, ExportWorker.createWorkRequest(clickTrackId))
}

private fun ClickTrackId.Database.toUniqueWorkName() = toString()
