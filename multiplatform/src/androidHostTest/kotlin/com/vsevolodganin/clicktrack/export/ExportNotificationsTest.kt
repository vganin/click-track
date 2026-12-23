package com.vsevolodganin.clicktrack.export

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.TextView
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.isVisible
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.notification.NotificationChannels
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class ExportNotificationsTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = ExportNotifications(
        application = application,
        notificationChannels = NotificationChannels(application, NotificationManagerCompat.from(application)),
        intentFactory = IntentFactory(application),
    )
    private val cancelIntent = PendingIntent.getBroadcast(application, 0, Intent("cancel"), PendingIntent.FLAG_IMMUTABLE)
    private val audioUri = Uri.parse("content://media/external/audio/media/1")
    private val otherAudioUri = Uri.parse("content://media/external/audio/media/2")

    private fun clickTrack(id: Long) = ClickTrackWithDatabaseId(
        id = ClickTrackId.Database(id),
        value = ClickTrack(
            name = "Track",
            cues = listOf(Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(90))),
            loop = false,
        ),
    )

    @Test
    fun `given running export when building notification then it shows progress and can be cancelled`() {
        val clickTrack = clickTrack(1)

        val notification = notifications.inProgress(clickTrack, progressPercent = 42, cancelIntent)

        assertEquals("Exporting “Track”", notification.text(Notification.EXTRA_TITLE))
        assertEquals("1:30 of audio", notification.text(Notification.EXTRA_TEXT))
        assertEquals("42%", notification.text(Notification.EXTRA_SUB_TEXT))
        assertEquals(listOf(cancelIntent), notification.actions.map { it.actionIntent })
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun `given running export when building collapsed view then only name and small track shape are shown`() {
        val clickTrack = clickTrack(1).value

        val view = exportingNotificationView(application, clickTrack, progressPercent = 42, isExpanded = false).apply(application, null)

        assertEquals("Exporting “Track”", view.findViewById<TextView>(R.id.notification_title).text.toString())
        assertFalse(view.findViewById<View>(R.id.notification_text).isVisible)
        assertTrue(view.findViewById<View>(R.id.notification_strip_compact).isVisible)
        assertFalse(view.findViewById<View>(R.id.notification_strip).isVisible)
    }

    @Test
    fun `given running export when building expanded view then length and large track shape are shown`() {
        val clickTrack = clickTrack(1).value

        val view = exportingNotificationView(application, clickTrack, progressPercent = 42, isExpanded = true).apply(application, null)

        assertEquals("1:30 of audio", view.findViewById<TextView>(R.id.notification_text).text.toString())
        assertFalse(view.findViewById<View>(R.id.notification_strip_compact).isVisible)
        assertTrue(view.findViewById<View>(R.id.notification_strip).isVisible)
    }

    @Test
    fun `given finished export when building notification then file can be played and shared`() {
        val clickTrack = clickTrack(1)

        val notification = notifications.finished(clickTrack, audioUri, folder = "Music/ClickTrack")

        val playIntent = shadowOf(notification.actions[0].actionIntent).savedIntent
        val chooser = shadowOf(notification.actions[1].actionIntent).savedIntent
        val shareIntent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("“Track” exported", notification.text(Notification.EXTRA_TITLE))
        assertEquals("1:30, saved in Music/ClickTrack", notification.text(Notification.EXTRA_TEXT))
        assertEquals(listOf("Play", "Share"), notification.actions.map { it.title.toString() })
        assertEquals(notification.actions[0].actionIntent, notification.contentIntent)
        assertEquals(audioUri, playIntent.data)
        assertEquals(audioUri, shareIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(notification.flags and Notification.FLAG_AUTO_CANCEL != 0)
    }

    @Test
    fun `given two finished exports when building notifications then each leads to its own file`() {
        val clickTracks = listOf(clickTrack(1), clickTrack(2))

        val (first, second) = clickTracks.zip(listOf(audioUri, otherAudioUri)) { clickTrack, uri ->
            notifications.finished(clickTrack, uri, folder = "Music")
        }

        assertNotEquals(first.contentIntent, second.contentIntent)
        assertNotEquals(first.actions[1].actionIntent, second.actions[1].actionIntent)
        assertEquals(audioUri, shadowOf(first.contentIntent).savedIntent.data)
    }

    @Test
    fun `given full storage when building failure notification then it says so and export can be retried`() {
        val clickTrack = clickTrack(7)

        val notification = notifications.failed(clickTrack, ExportFailureReason.NOT_ENOUGH_STORAGE)

        val retryIntent = shadowOf(notification.actions.single().actionIntent).savedIntent
        assertEquals("Couldn’t export “Track”", notification.text(Notification.EXTRA_TITLE))
        assertEquals("Not enough storage. Free up some space, then try again.", notification.text(Notification.EXTRA_TEXT))
        assertEquals("Try again", notification.actions.single().title.toString())
        assertEquals(ExportRetryReceiver::class.java.name, retryIntent.component?.className)
    }

    @Test
    fun `given export when building notifications then progress updates do not pop up again but the result does`() {
        val clickTrack = clickTrack(1)

        val progress = notifications.inProgress(clickTrack, progressPercent = 42, cancelIntent)
        val results = listOf(
            notifications.finished(clickTrack, audioUri, folder = "Music"),
            notifications.failed(clickTrack, ExportFailureReason.UNKNOWN),
        )

        assertTrue(progress.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertTrue(results.all { it.flags and Notification.FLAG_ONLY_ALERT_ONCE == 0 })
    }

    @Test
    fun `given turned off notifications when checking a result then it cannot be shown`() {
        val manager = NotificationManagerCompat.from(application)
        val result = notifications.finished(clickTrack(1), audioUri, folder = "Music")
        val canShowBefore = manager.canShow(result)

        shadowOf(application.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)

        assertTrue(canShowBefore)
        assertFalse(manager.canShow(result))
    }

    private fun Notification.text(key: String): String = extras.getCharSequence(key).toString()
}
