package com.vsevolodganin.clicktrack.player

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import android.util.DisplayMetrics
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.ui.piece.cueStripSegments
import kotlin.math.min
import kotlin.math.roundToInt

fun playingNowNotificationBuilder(
    context: Context,
    channelId: String,
    content: PlayingNowNotificationContent,
    contentIntent: PendingIntent?,
    actionIntents: Map<PlayingNowAction, PendingIntent>,
): Notification.Builder {
    val isColorizationSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    val builder = if (isColorizationSupported) {
        Notification.Builder(context, channelId).setColorized(true)
    } else {
        @Suppress("DEPRECATION")
        Notification.Builder(context)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
    }

    val compactActionIndices = content.actions.indices.filter { content.actions[it].type in COMPACT_ACTIONS }.toIntArray()

    builder
        .setSmallIcon(R.drawable.ic_notification)
        .setColor(ResourcesCompat.getColor(context.resources, R.color.blood_red, null))
        .setContentTitle(content.title)
        .setContentText(content.text)
        .setSubText(content.status)
        .setContentIntent(contentIntent)
        .setDeleteIntent(actionIntents[PlayingNowAction.STOP])
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setOngoing(true)

    content.actions.forEach { action ->
        builder.addAction(
            Notification.Action.Builder(
                Icon.createWithResource(context, action.type.icon),
                action.label,
                actionIntents[action.type],
            ).build(),
        )
    }

    return if (isColorizationSupported) {
        builder
            .setCustomContentView(playingNowNotificationView(context, content, isExpanded = false))
            .setCustomBigContentView(playingNowNotificationView(context, content, isExpanded = true))
            .setStyle(Notification.DecoratedMediaCustomViewStyle().setShowActionsInCompactView(*compactActionIndices))
    } else {
        builder.setStyle(Notification.MediaStyle().setShowActionsInCompactView(*compactActionIndices))
    }
}

fun playingNowNotificationView(context: Context, content: PlayingNowNotificationContent, isExpanded: Boolean): RemoteViews {
    val next = content.next.takeIf { isExpanded }
    val strip = content.track.takeIf { isExpanded }?.let { cueStripBitmap(context.resources.displayMetrics, it) }

    return RemoteViews(context.packageName, R.layout.notification_playing_now).apply {
        setTextViewText(R.id.notification_title, content.title)
        setTextViewText(R.id.notification_text, content.text)
        setTextViewText(R.id.notification_next, next)
        setViewVisibility(R.id.notification_next, if (next != null) View.VISIBLE else View.GONE)
        setImageViewBitmap(R.id.notification_strip, strip)
        setViewVisibility(R.id.notification_strip, if (strip != null) View.VISIBLE else View.GONE)
    }
}

private fun cueStripBitmap(metrics: DisplayMetrics, track: PlayingNowNotificationContent.Track): Bitmap? {
    val segments = track.clickTrack.cueStripSegments().ifEmpty { return null }
    val screenWidth = min(metrics.widthPixels, metrics.heightPixels) / metrics.density
    val width = min(screenWidth, MAX_STRIP_WIDTH_DP) * metrics.density
    val height = STRIP_HEIGHT_DP * metrics.density
    val gap = min(STRIP_GAP_DP * metrics.density, width / segments.size / 4)
    val bitmap = createBitmap(width.roundToInt(), height.roundToInt())
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    segments.forEachIndexed { index, segment ->
        val left = segment.start * width
        val right = segment.end * width - if (index == segments.lastIndex) 0f else gap
        if (right <= left) return@forEachIndexed

        val radius = min(STRIP_CORNER_RADIUS_DP * metrics.density, (right - left) / 3)
        val shape = Path().apply { addRoundRect(RectF(left, 0f, right, height), radius, radius, Path.Direction.CW) }
        val fill = Path().apply { addRect(left, height * (1f - segment.fillLevel), right, height, Path.Direction.CW) }
        fill.op(shape, Path.Op.INTERSECT)

        paint.color = STRIP_TRACK_COLOR
        canvas.drawPath(shape, paint)
        paint.color = if (index == track.cueIndex) Color.WHITE else STRIP_IDLE_COLOR
        canvas.drawPath(fill, paint)
    }

    return bitmap
}

@get:DrawableRes
private val PlayingNowAction.icon: Int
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
private const val STRIP_HEIGHT_DP = 32f
private const val MAX_STRIP_WIDTH_DP = 400f
private const val STRIP_GAP_DP = 2f
private const val STRIP_CORNER_RADIUS_DP = 3f
private const val STRIP_TRACK_COLOR = 0x29FFFFFF
private const val STRIP_IDLE_COLOR = 0x6BFFFFFF
