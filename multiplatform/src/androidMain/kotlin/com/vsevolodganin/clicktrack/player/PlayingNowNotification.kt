package com.vsevolodganin.clicktrack.player

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC
import androidx.core.content.res.ResourcesCompat
import com.vsevolodganin.clicktrack.multiplatform.R

data class PlayingNowNotificationContent(
    val title: String,
    val text: String,
    val isPaused: Boolean,
    val stopLabel: String,
    val pauseLabel: String,
    val resumeLabel: String,
)

data class PlayingNowNotificationIntents(
    val content: PendingIntent?,
    val stop: PendingIntent?,
    val pause: PendingIntent?,
    val resume: PendingIntent?,
)

fun buildPlayingNowNotification(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    intents: PlayingNowNotificationIntents,
): Notification {
    val compatNotification = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(ResourcesCompat.getColor(context.resources, R.color.blood_red, null))
        .setColorized(true)
        .setContentTitle(content.title)
        .setContentText(content.text)
        .setContentIntent(intents.content)
        .setDeleteIntent(intents.stop)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setVisibility(VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
        .setOngoing(true)
        .addAction(R.drawable.ic_notification_stop, content.stopLabel, intents.stop)
        .run {
            if (content.isPaused) {
                addAction(R.drawable.ic_notification_play, content.resumeLabel, intents.resume)
            } else {
                addAction(R.drawable.ic_notification_pause, content.pauseLabel, intents.pause)
            }
        }
        .build()
        .apply { flags = flags or Notification.FLAG_FOREGROUND_SERVICE }

    return Notification.Builder.recoverBuilder(context, compatNotification)
        .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1))
        .build()
}
