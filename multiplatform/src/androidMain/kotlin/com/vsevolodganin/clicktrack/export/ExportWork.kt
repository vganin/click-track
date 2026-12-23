package com.vsevolodganin.clicktrack.export

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.vsevolodganin.clicktrack.model.ClickTrackId

fun WorkManager.enqueueExport(
    clickTrackId: ClickTrackId.Database,
    request: OneTimeWorkRequest = ExportWorker.createWorkRequest(
        clickTrackId,
    ),
) {
    enqueueUniqueWork(clickTrackId.toUniqueWorkName(), ExistingWorkPolicy.REPLACE, request)
}

fun WorkManager.cancelExport(clickTrackId: ClickTrackId.Database) {
    cancelUniqueWork(clickTrackId.toUniqueWorkName())
}

private fun ClickTrackId.Database.toUniqueWorkName() = toString()
