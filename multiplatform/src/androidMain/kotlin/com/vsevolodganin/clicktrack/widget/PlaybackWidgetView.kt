package com.vsevolodganin.clicktrack.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import androidx.core.content.res.ResourcesCompat
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.cueStripBitmap
import com.vsevolodganin.clicktrack.player.PlayingNowItem

enum class PlaybackWidgetSize(val minWidthDp: Int, val minHeightDp: Int, @param:LayoutRes val layout: Int) {
    SMALL(minWidthDp = 110, minHeightDp = 40, layout = R.layout.widget_playback_small),
    MEDIUM(minWidthDp = 245, minHeightDp = 40, layout = R.layout.widget_playback_medium),
    WIDE(minWidthDp = 330, minHeightDp = 40, layout = R.layout.widget_playback_medium),
    LARGE(minWidthDp = 245, minHeightDp = 120, layout = R.layout.widget_playback_large),
    TALL(minWidthDp = 245, minHeightDp = 170, layout = R.layout.widget_playback_large),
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
    val strip = content.track?.item?.toStripBitmap(context)

    fun view(size: PlaybackWidgetSize) = playbackWidgetView(context, content, size, intents, strip)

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
    strip: Bitmap? = content.track?.item?.toStripBitmap(context),
): RemoteViews = RemoteViews(context.packageName, size.layout).apply {
    setTextViewText(R.id.widget_tempo, content.tempo)
    setTextViewText(R.id.widget_unit, content.tempoUnit)
    setButton(R.id.widget_play, content.play, intents)
    if (size != PlaybackWidgetSize.SMALL) {
        val isTempoInText = size == PlaybackWidgetSize.MEDIUM && content.track != null
        setTextViewText(R.id.widget_title, content.title)
        setTextViewText(R.id.widget_text, if (isTempoInText) content.track.textWithTempo else content.text)
        setButton(R.id.widget_previous, content.previous, intents)
        setButton(R.id.widget_next, content.next, intents)
        if (size.layout == R.layout.widget_playback_medium) {
            val isWide = size == PlaybackWidgetSize.WIDE
            setViewVisibility(R.id.widget_tempo_group, if (isTempoInText) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.widget_text_gap, if (isWide) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_text_group, if (isWide || isTempoInText) View.VISIBLE else View.INVISIBLE)
        }
    }
    if (size.layout == R.layout.widget_playback_large) {
        val isTrackShown = size == PlaybackWidgetSize.TALL && content.track != null
        content.track?.let { setButton(R.id.widget_stop, it.stop, intents) }
        setViewVisibility(R.id.widget_stop, if (content.track != null) View.VISIBLE else View.GONE)
        setTextViewText(R.id.widget_next_cue, content.track?.nextCue)
        setViewVisibility(R.id.widget_next_cue, if (isTrackShown) View.VISIBLE else View.GONE)
        setImageViewBitmap(R.id.widget_strip, strip.takeIf { isTrackShown })
        setViewVisibility(R.id.widget_strip, if (isTrackShown && strip != null) View.VISIBLE else View.GONE)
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
        PlaybackWidgetAction.PAUSE -> R.drawable.ic_notification_pause
        PlaybackWidgetAction.STOP -> R.drawable.ic_notification_stop
        PlaybackWidgetAction.SLOWER -> R.drawable.ic_notification_slower
        PlaybackWidgetAction.FASTER -> R.drawable.ic_notification_faster
        PlaybackWidgetAction.PREVIOUS_CUE -> R.drawable.ic_notification_previous
        PlaybackWidgetAction.NEXT_CUE -> R.drawable.ic_notification_next
    }

private fun PlayingNowItem.Track.toStripBitmap(context: Context): Bitmap? {
    val currentColor = ResourcesCompat.getColor(context.resources, R.color.blood_red, null)
    return cueStripBitmap(
        metrics = context.resources.displayMetrics,
        clickTrack = clickTrack,
        trackColor = STRIP_TRACK_COLOR,
        heightDp = STRIP_HEIGHT_DP,
        fillColor = { index -> if (index == cueIndex) currentColor else STRIP_IDLE_COLOR },
    )
}

private const val STRIP_HEIGHT_DP = 20f
private const val STRIP_TRACK_COLOR = 0x29808080
private const val STRIP_IDLE_COLOR = 0x80808080.toInt()
