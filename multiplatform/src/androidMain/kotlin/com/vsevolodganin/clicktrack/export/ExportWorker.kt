package com.vsevolodganin.clicktrack.export

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.vsevolodganin.clicktrack.applicationComponent
import com.vsevolodganin.clicktrack.common.MediaStoreAccess
import com.vsevolodganin.clicktrack.common.audioFolder
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Inject
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.firstOrNull

class ExportWorker(private val appContext: Context, workerParams: WorkerParameters) : CoroutineWorker(appContext, workerParams) {
    companion object {
        fun createWorkRequest(clickTrackId: ClickTrackId.Database): OneTimeWorkRequest {
            return OneTimeWorkRequestBuilder<ExportWorker>()
                .setInputData(
                    workDataOf(
                        InputKeys.CLICK_TRACK_ID to clickTrackId.value,
                    ),
                )
                .build()
        }

        private const val TAG = "ExportWorker"
        private val PROGRESS_UPDATE_INTERVAL = 500.milliseconds
    }

    // Need unique id to show multiple progress notifications and we can't use string tags
    private val progressNotificationId = id.leastSignificantBits.toInt()

    @Inject
    private lateinit var workManager: WorkManager

    @Inject
    private lateinit var clickTrackRepository: ClickTrackRepository

    @Inject
    private lateinit var exportToAudioFile: ExportToAudioFile

    @Inject
    private lateinit var mediaStoreAccess: MediaStoreAccess

    @Inject
    private lateinit var notificationManager: NotificationManagerCompat

    @Inject
    private lateinit var exportNotifications: ExportNotifications

    @Inject
    private lateinit var exportTracker: ExportTracker

    @Inject
    private lateinit var logger: Logger

    init {
        appContext.applicationComponent
            .exportWorkerComponentFactory
            .create()
            .inject(this)
    }

    override suspend fun doWork(): Result {
        val clickTrackId = inputData.getLong(InputKeys.CLICK_TRACK_ID, -1)
            .takeIf { it >= 0 }
            ?.let(ClickTrackId::Database)
            ?: return Result.failure()

        val clickTrack = clickTrackRepository.getById(clickTrackId).firstOrNull()
            ?: return Result.failure()

        notificationManager.cancelExportResult(clickTrackId)

        exportTracker.start(clickTrackId, id, clickTrack.value)
        try {
            val export = try {
                showProgressInForeground(clickTrack)
                export(clickTrack)
            } finally {
                notificationManager.cancel(progressNotificationId)
            }

            currentCoroutineContext().ensureActive()

            return if (export != null) reportFinished(clickTrack, export) else reportFailed(clickTrack)
        } finally {
            exportTracker.stop(clickTrackId, id)
        }
    }

    private fun reportFinished(clickTrack: ClickTrackWithDatabaseId, export: SavedExport): Result {
        val state = ExportState.Finished(
            clickTrack = clickTrack.value,
            fileSize = Formatter.formatShortFileSize(appContext, export.bytes),
            isListening = false,
        )
        val isNotified = notifyResult(clickTrack.id, exportNotifications.finished(clickTrack, export.uri, audioFolder))
        exportTracker.finish(clickTrack.id, id, state, export.uri, isNotified)
        return Result.success()
    }

    private fun reportFailed(clickTrack: ClickTrackWithDatabaseId): Result {
        val reason = ExportFailureReason.of(clickTrack.value.durationInTime, appContext.cacheDir.usableSpace)
        val isNotified = notifyResult(clickTrack.id, exportNotifications.failed(clickTrack, reason))
        exportTracker.finish(clickTrack.id, id, ExportState.Failed(clickTrack.value, reason), file = null, isNotified)
        return Result.failure()
    }

    private suspend fun export(clickTrack: ClickTrackWithDatabaseId): SavedExport? {
        var lastPercent = 0
        var lastNotifiedPercent = 0
        var lastUpdate = TimeSource.Monotonic.markNow()

        val temporaryFile = exportToAudioFile.export(
            clickTrack = clickTrack.value,
            reportProgress = { progress ->
                val percent = (progress * 100).roundToInt().coerceIn(0, 100)
                if (percent != lastPercent) {
                    lastPercent = percent
                    exportTracker.updateProgress(clickTrack.id, id, progress.coerceIn(0f, 1f))
                }
                if (percent != lastNotifiedPercent && lastUpdate.elapsedNow() >= PROGRESS_UPDATE_INTERVAL) {
                    lastNotifiedPercent = percent
                    lastUpdate = TimeSource.Monotonic.markNow()
                    notify(tag = null, progressNotificationId, progressNotification(clickTrack, percent))
                }
            },
        ) ?: return null

        return try {
            val bytes = temporaryFile.length()
            mediaStoreAccess.addAudioFile(temporaryFile, clickTrack.value.name)?.let { SavedExport(it, bytes) }
        } finally {
            temporaryFile.delete()
        }
    }

    private suspend fun showProgressInForeground(clickTrack: ClickTrackWithDatabaseId) {
        val notification = progressNotification(clickTrack, percent = 0)
        val foregroundInfo = ForegroundInfo(
            progressNotificationId,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0,
        )

        try {
            setForeground(foregroundInfo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            logger.logError(TAG, "Failed to export in the foreground", e)
            notify(tag = null, progressNotificationId, notification)
        }
    }

    private fun progressNotification(clickTrack: ClickTrackWithDatabaseId, percent: Int): Notification {
        return exportNotifications.inProgress(clickTrack, percent, cancelIntent = workManager.createCancelPendingIntent(id))
    }

    private fun notifyResult(clickTrackId: ClickTrackId.Database, notification: Notification): Boolean {
        notify(clickTrackId.exportResultTag(), R.id.notification_export_result, notification)
        return notificationManager.canShow(notification)
    }

    private fun notify(tag: String?, notificationId: Int, notification: Notification) {
        if (ActivityCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            notificationManager.notify(tag, notificationId, notification)
        }
    }

    private class SavedExport(val uri: Uri, val bytes: Long)

    private object InputKeys {
        const val CLICK_TRACK_ID = "click_track_id"
    }
}

fun NotificationManagerCompat.canShow(notification: Notification): Boolean {
    val channel = NotificationCompat.getChannelId(notification)?.let(::getNotificationChannelCompat)
    return areNotificationsEnabled() && channel?.importance != NotificationManagerCompat.IMPORTANCE_NONE
}

fun NotificationManagerCompat.cancelExportResult(clickTrackId: ClickTrackId.Database) {
    cancel(clickTrackId.exportResultTag(), R.id.notification_export_result)
}

private fun ClickTrackId.Database.exportResultTag() = value.toString()
