package com.vsevolodganin.clicktrack.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import com.vsevolodganin.clicktrack.multiplatform.R

enum class PlaybackWidgetSize(val minWidthDp: Int, val minHeightDp: Int, @param:LayoutRes val layout: Int) {
    SMALL(minWidthDp = 110, minHeightDp = 40, layout = R.layout.widget_playback_small),
    MEDIUM(minWidthDp = 245, minHeightDp = 40, layout = R.layout.widget_playback_medium),
    LARGE(minWidthDp = 245, minHeightDp = 120, layout = R.layout.widget_playback_large),
    ;

    companion object {
        fun fitting(widthDp: Int, heightDp: Int): PlaybackWidgetSize {
            return entries.lastOrNull { widthDp >= it.minWidthDp && heightDp >= it.minHeightDp } ?: SMALL
        }
    }
}

class PlaybackWidgetIntents(val open: PendingIntent, val actions: Map<PlaybackWidgetAction, PendingIntent>)

fun playbackWidgetViews(
    context: Context,
    content: PlaybackWidgetContent,
    intents: PlaybackWidgetIntents,
    options: Bundle,
): RemoteViews {
    fun view(size: PlaybackWidgetSize) = playbackWidgetView(context, content, size, intents)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return RemoteViews(PlaybackWidgetSize.entries.associate { SizeF(it.minWidthDp.toFloat(), it.minHeightDp.toFloat()) to view(it) })
    }

    val landscape = PlaybackWidgetSize.fitting(
        widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, PlaybackWidgetSize.MEDIUM.minWidthDp),
        heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, PlaybackWidgetSize.MEDIUM.minHeightDp),
    )
    val portrait = PlaybackWidgetSize.fitting(
        widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, PlaybackWidgetSize.MEDIUM.minWidthDp),
        heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, PlaybackWidgetSize.MEDIUM.minHeightDp),
    )
    return RemoteViews(view(landscape), view(portrait))
}

fun playbackWidgetView(
    context: Context,
    content: PlaybackWidgetContent,
    size: PlaybackWidgetSize,
    intents: PlaybackWidgetIntents?,
): RemoteViews = RemoteViews(context.packageName, size.layout).apply {
    setTextViewText(R.id.widget_tempo, content.tempo)
    setTextViewText(R.id.widget_unit, content.tempoUnit)
    setButton(R.id.widget_play, content.play, intents)
    if (size != PlaybackWidgetSize.SMALL) {
        setButton(R.id.widget_slower, content.slower, intents)
        setButton(R.id.widget_faster, content.faster, intents)
    }
    if (size == PlaybackWidgetSize.LARGE) {
        setTextViewText(R.id.widget_title, content.title)
        setTextViewText(R.id.widget_text, content.text)
    }
    if (intents != null) {
        setOnClickPendingIntent(android.R.id.background, intents.open)
    }
}

private fun RemoteViews.setButton(@IdRes id: Int, button: PlaybackWidgetButton, intents: PlaybackWidgetIntents?) {
    setImageViewResource(id, button.action.icon)
    setContentDescription(id, button.label)
    if (intents != null) {
        setOnClickPendingIntent(id, intents.actions[button.action])
    }
}

@get:DrawableRes
private val PlaybackWidgetAction.icon: Int
    get() = when (this) {
        PlaybackWidgetAction.START_METRONOME, PlaybackWidgetAction.RESUME -> R.drawable.ic_notification_play
        PlaybackWidgetAction.STOP -> R.drawable.ic_notification_stop
        PlaybackWidgetAction.SLOWER -> R.drawable.ic_notification_slower
        PlaybackWidgetAction.FASTER -> R.drawable.ic_notification_faster
    }
