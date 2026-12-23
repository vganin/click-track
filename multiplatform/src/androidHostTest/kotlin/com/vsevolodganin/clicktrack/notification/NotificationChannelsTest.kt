package com.vsevolodganin.clicktrack.notification

import android.app.Application
import androidx.core.app.NotificationManagerCompat
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import org.junit.Test

class NotificationChannelsTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val notificationManager = NotificationManagerCompat.from(application)

    @Test
    fun `given application when creating channels then silent channels exist and only export results pop up`() {
        val channels = NotificationChannels(application, notificationManager)

        val created = listOf(channels.export, channels.exportResult, channels.playingNow)
            .map { notificationManager.getNotificationChannelCompat(it)!! }

        assertEquals(listOf("Export progress", "Export results", "Playing Now"), created.map { it.name.toString() })
        assertEquals(listOf(null, null, null), created.map { it.sound })
        assertEquals(listOf(false, false, false), created.map { it.shouldVibrate() })
        assertEquals(
            listOf(
                NotificationManagerCompat.IMPORTANCE_DEFAULT,
                NotificationManagerCompat.IMPORTANCE_HIGH,
                NotificationManagerCompat.IMPORTANCE_DEFAULT,
            ),
            created.map { it.importance },
        )
    }
}
