package com.vsevolodganin.clicktrack.player

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.DrawableRes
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

fun playingNowNotificationBuilder(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    intents: PlayingNowNotificationIntents,
): Notification.Builder {
    fun action(@DrawableRes icon: Int, label: String, intent: PendingIntent?): Notification.Action {
        return Notification.Action.Builder(Icon.createWithResource(context, icon), label, intent).build()
    }

    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(context, channelId).setColorized(true)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
    }

    return builder
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(ResourcesCompat.getColor(context.resources, R.color.blood_red, null))
        .setContentTitle(content.title)
        .setContentText(content.text)
        .setContentIntent(intents.content)
        .setDeleteIntent(intents.stop)
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setOngoing(true)
        .addAction(action(R.drawable.ic_notification_stop, content.stopLabel, intents.stop))
        .addAction(
            if (content.isPaused) {
                action(R.drawable.ic_notification_play, content.resumeLabel, intents.resume)
            } else {
                action(R.drawable.ic_notification_pause, content.pauseLabel, intents.pause)
            },
        )
        .setStyle(Notification.MediaStyle().setShowActionsInCompactView(0, 1))
}
