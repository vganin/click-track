package com.vsevolodganin.clicktrack.player

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.Build
import android.util.DisplayMetrics
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.cueStripBitmap

fun playingNowNotificationBuilder(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    contentIntent: PendingIntent?,
    actionIntents: Map<PlayingNowAction, PendingIntent>,
): Notification.Builder {
    val builder = notificationBuilder(context, channelId, content, contentIntent, actionIntents)
    val compactActionIndices = compactActionIndices(content)

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        builder
            .setColorized(true)
            .setCustomContentView(playingNowNotificationView(context, content, isExpanded = false))
            .setCustomBigContentView(playingNowNotificationView(context, content, isExpanded = true))
            .setStyle(Notification.DecoratedMediaCustomViewStyle().setShowActionsInCompactView(*compactActionIndices))
    } else {
        builder.setStyle(Notification.MediaStyle().setShowActionsInCompactView(*compactActionIndices))
    }
}

fun playerNotificationBuilder(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    contentIntent: PendingIntent?,
    actionIntents: Map<PlayingNowAction, PendingIntent>,
    sessionToken: MediaSession.Token,
    artwork: Bitmap?,
): Notification.Builder {
    return notificationBuilder(context, channelId, content, contentIntent, actionIntents)
        .setLargeIcon(artwork)
        .setStyle(
            Notification.MediaStyle()
                .setMediaSession(sessionToken)
                .setShowActionsInCompactView(*compactActionIndices(content)),
        )
}

fun startingNotification(context: Context, channelId: String): Notification {
    return notificationBuilder(context, channelId)
        .setContentTitle(context.getString(R.string.shortcuts_metronome))
        .build()
}

private fun compactActionIndices(content: PlayingNowNotificationContent): IntArray {
    return content.buttons.indices.filter { content.buttons[it].action in COMPACT_ACTIONS }.toIntArray()
}

private fun notificationBuilder(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    contentIntent: PendingIntent?,
    actionIntents: Map<PlayingNowAction, PendingIntent>,
): Notification.Builder {
    val builder = notificationBuilder(context, channelId)
        .setContentTitle(content.title)
        .setContentText(content.text)
        .setSubText(content.status)
        .setContentIntent(contentIntent)
        .setDeleteIntent(actionIntents[PlayingNowAction.STOP])

    content.buttons.forEach { button ->
        builder.addAction(
            Notification.Action.Builder(
                Icon.createWithResource(context, button.action.icon),
                button.label,
                actionIntents[button.action],
            ).build(),
        )
    }

    return builder
}

private fun notificationBuilder(context: Context, channelId: String): Notification.Builder {
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(context, channelId)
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
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setOngoing(true)
}

fun playingNowNotificationView(context: Context, content: PlayingNowNotificationContent, isExpanded: Boolean): RemoteViews {
    val next = content.next.takeIf { isExpanded }
    val strip = content.track.takeIf { isExpanded }?.toBitmap(context.resources.displayMetrics)

    return RemoteViews(context.packageName, R.layout.notification_playing_now).apply {
        setTextViewText(R.id.notification_title, content.title)
        setTextViewText(R.id.notification_text, content.text)
        setTextViewText(R.id.notification_next, next)
        setViewVisibility(R.id.notification_next, if (next != null) View.VISIBLE else View.GONE)
        setImageViewBitmap(R.id.notification_strip, strip)
        setViewVisibility(R.id.notification_strip, if (strip != null) View.VISIBLE else View.GONE)
    }
}

private fun PlayingNowNotificationContent.Track.toBitmap(metrics: DisplayMetrics): Bitmap? {
    return cueStripBitmap(
        metrics = metrics,
        clickTrack = clickTrack,
        trackColor = STRIP_TRACK_COLOR,
        fillColor = { index -> if (index == cueIndex) Color.WHITE else STRIP_IDLE_COLOR },
    )
}

@get:DrawableRes
val PlayingNowAction.icon: Int
    get() = when (this) {
        PlayingNowAction.PREVIOUS_CUE -> R.drawable.ic_notification_previous
        PlayingNowAction.NEXT_CUE -> R.drawable.ic_notification_next
        PlayingNowAction.SLOWER -> R.drawable.ic_notification_slower
        PlayingNowAction.FASTER -> R.drawable.ic_notification_faster
        PlayingNowAction.PAUSE -> R.drawable.ic_notification_pause
        PlayingNowAction.RESUME -> R.drawable.ic_notification_play
        PlayingNowAction.STOP -> R.drawable.ic_notification_stop
    }

private val COMPACT_ACTIONS = setOf(PlayingNowAction.PAUSE, PlayingNowAction.RESUME, PlayingNowAction.STOP)
private const val STRIP_TRACK_COLOR = 0x29FFFFFF
private const val STRIP_IDLE_COLOR = 0x6BFFFFFF
