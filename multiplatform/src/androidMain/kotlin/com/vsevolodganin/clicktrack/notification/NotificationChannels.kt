package com.vsevolodganin.clicktrack.notification

import android.app.Application
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.multiplatform.R
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(ApplicationScope::class)
@Inject
class NotificationChannels(
    private val application: Application,
    private val notificationManager: NotificationManagerCompat,
) {
    val playingNow = "playing_now"
    val export = "export"
    val exportResult = "export_result"

    init {
        createChannel(
            id = export,
            nameRes = R.string.notification_channel_export,
        )
        createChannel(
            id = exportResult,
            nameRes = R.string.notification_channel_export_result,
            importance = NotificationManagerCompat.IMPORTANCE_HIGH,
        )
        createChannel(
            id = playingNow,
            nameRes = R.string.notification_channel_playing_now,
        )
    }

    private fun createChannel(id: String, @StringRes nameRes: Int, importance: Int = NotificationManagerCompat.IMPORTANCE_DEFAULT) {
        val channel = NotificationChannelCompat.Builder(id, importance)
            .setName(application.getString(nameRes))
            .setVibrationEnabled(false)
            .setSound(null, null)
            .build()
        notificationManager.createNotificationChannel(channel)
    }
}
