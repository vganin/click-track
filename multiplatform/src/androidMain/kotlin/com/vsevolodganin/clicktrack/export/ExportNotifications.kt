package com.vsevolodganin.clicktrack.export

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.res.ResourcesCompat
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.CueStripProgress
import com.vsevolodganin.clicktrack.notification.NotificationChannels
import com.vsevolodganin.clicktrack.notification.cueStripBitmap
import com.vsevolodganin.clicktrack.utils.time.toClockString
import dev.zacsweers.metro.Inject

@Inject
class ExportNotifications(
    private val application: Application,
    private val notificationChannels: NotificationChannels,
    private val intentFactory: IntentFactory,
) {
    fun inProgress(clickTrack: ClickTrackWithDatabaseId, progressPercent: Int, cancelIntent: PendingIntent): Notification {
        return builder(notificationChannels.export)
            .setOnlyAlertOnce(true)
            .setContentTitle(application.getString(R.string.export_notification_in_progress, clickTrack.value.name))
            .setContentText(
                application.getString(R.string.export_notification_in_progress_text, clickTrack.value.durationInTime.toClockString()),
            )
            .setSubText("$progressPercent%")
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openExportIntent(clickTrack.id))
            .addAction(0, application.getString(android.R.string.cancel), cancelIntent)
            .setCustomContentView(exportingNotificationView(application, clickTrack.value, progressPercent, isExpanded = false))
            .setCustomBigContentView(exportingNotificationView(application, clickTrack.value, progressPercent, isExpanded = true))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .build()
    }

    fun finished(clickTrack: ClickTrackWithDatabaseId, audioUri: Uri, folder: String): Notification {
        val playIntent = playIntent(audioUri)
        val duration = clickTrack.value.durationInTime.toClockString()

        return resultBuilder()
            .setContentTitle(application.getString(R.string.export_notification_finished, clickTrack.value.name))
            .setContentText(application.getString(R.string.export_notification_finished_text, duration, folder))
            .setAutoCancel(true)
            .setContentIntent(playIntent)
            .addAction(0, application.getString(R.string.export_notification_play), playIntent)
            .addAction(0, application.getString(R.string.export_notification_share), shareIntent(clickTrack.id, audioUri))
            .build()
    }

    fun failed(clickTrack: ClickTrackWithDatabaseId, reason: ExportFailureReason): Notification {
        val text = application.getString(
            when (reason) {
                ExportFailureReason.NOT_ENOUGH_STORAGE -> R.string.export_notification_failed_storage
                ExportFailureReason.UNKNOWN -> R.string.export_notification_failed_unknown
            },
        )

        return resultBuilder()
            .setContentTitle(application.getString(R.string.export_notification_failed, clickTrack.value.name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openExportIntent(clickTrack.id))
            .addAction(0, application.getString(R.string.export_notification_try_again), retryIntent(clickTrack.id))
            .build()
    }

    private fun resultBuilder(): NotificationCompat.Builder {
        return builder(notificationChannels.exportResult)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0))
    }

    private fun builder(channelId: String): NotificationCompat.Builder {
        return NotificationCompat.Builder(application, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ResourcesCompat.getColor(application.resources, R.color.blood_red, null))
    }

    private fun openExportIntent(id: ClickTrackId.Database): PendingIntent {
        return PendingIntent.getActivity(application, 0, intentFactory.navigateExport(id), PENDING_INTENT_FLAGS)
    }

    private fun playIntent(audioUri: Uri): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(audioUri, AUDIO_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(application, 0, intent, PENDING_INTENT_FLAGS)
    }

    private fun shareIntent(id: ClickTrackId.Database, audioUri: Uri): PendingIntent {
        val chooser = shareAudioIntent(audioUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(application, id.value.toInt(), chooser, PENDING_INTENT_FLAGS)
    }

    private fun retryIntent(id: ClickTrackId.Database): PendingIntent {
        return PendingIntent.getBroadcast(application, 0, ExportRetryReceiver.intent(application, id), PENDING_INTENT_FLAGS)
    }

    private companion object {
        const val PENDING_INTENT_FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}

fun shareAudioIntent(audioUri: Uri): Intent {
    val intent = Intent(Intent.ACTION_SEND)
        .setType(AUDIO_TYPE)
        .putExtra(Intent.EXTRA_STREAM, audioUri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply { clipData = ClipData.newRawUri(null, audioUri) }
    return Intent.createChooser(intent, null)
}

fun exportingNotificationView(context: Context, clickTrack: ClickTrack, progressPercent: Int, isExpanded: Boolean): RemoteViews {
    val strip = cueStripBitmap(
        metrics = context.resources.displayMetrics,
        clickTrack = clickTrack,
        trackColor = STRIP_TRACK_COLOR,
        heightDp = if (isExpanded) EXPANDED_STRIP_HEIGHT_DP else COMPACT_STRIP_HEIGHT_DP,
        progress = CueStripProgress(progressPercent / 100f, ResourcesCompat.getColor(context.resources, R.color.blood_red, null)),
        fillColor = { STRIP_IDLE_COLOR },
    )
    val visibleStrip = if (isExpanded) R.id.notification_strip else R.id.notification_strip_compact
    val hiddenStrip = if (isExpanded) R.id.notification_strip_compact else R.id.notification_strip

    return RemoteViews(context.packageName, R.layout.notification_exporting).apply {
        setTextViewText(R.id.notification_title, context.getString(R.string.export_notification_in_progress, clickTrack.name))
        setTextViewText(
            R.id.notification_text,
            context.getString(R.string.export_notification_in_progress_text, clickTrack.durationInTime.toClockString()),
        )
        setViewVisibility(R.id.notification_text, if (isExpanded) View.VISIBLE else View.GONE)
        setImageViewBitmap(visibleStrip, strip)
        setViewVisibility(visibleStrip, if (strip != null) View.VISIBLE else View.GONE)
        setViewVisibility(hiddenStrip, View.GONE)
    }
}

private const val AUDIO_TYPE = "audio/*"
private const val EXPANDED_STRIP_HEIGHT_DP = 32f
private const val COMPACT_STRIP_HEIGHT_DP = 16f
private const val STRIP_TRACK_COLOR = 0x1F808080
private const val STRIP_IDLE_COLOR = 0x66A53030
