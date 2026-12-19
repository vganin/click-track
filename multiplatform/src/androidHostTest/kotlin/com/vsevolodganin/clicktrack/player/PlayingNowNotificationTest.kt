package com.vsevolodganin.clicktrack.player

import android.app.Application
import android.app.Notification
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class PlayingNowNotificationTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `given playing content when building notification then it is a red colorized media notification without session`() {
        val content = content(isPaused = false)

        val notification = build(content)

        assertEquals(Notification.MediaStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
        assertFalse(notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_COLORIZED))
        assertEquals(ResourcesCompat.getColor(application.resources, R.color.blood_red, null), notification.color)
        assertEquals(listOf(0, 1), notification.extras.getIntArray(Notification.EXTRA_COMPACT_ACTIONS)?.toList())
    }

    @Test
    fun `given playing content when building notification then actions are stop and pause`() {
        val content = content(isPaused = false)

        val notification = build(content)

        assertEquals(listOf("Stop", "Pause"), notification.actions.map { it.title.toString() })
        assertEquals(
            listOf(R.drawable.ic_notification_stop, R.drawable.ic_notification_pause),
            notification.actions.map { it.getIcon().resId },
        )
    }

    @Test
    fun `given paused content when building notification then actions are stop and resume`() {
        val content = content(isPaused = true)

        val notification = build(content)

        assertEquals(listOf("Stop", "Resume"), notification.actions.map { it.title.toString() })
        assertEquals(
            listOf(R.drawable.ic_notification_stop, R.drawable.ic_notification_play),
            notification.actions.map { it.getIcon().resId },
        )
    }

    @Test
    fun `given content when building notification then it shows title and text`() {
        val content = content(isPaused = false)

        val notification = build(content)

        assertEquals("Playing now", notification.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals("Metronome", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertNull(notification.publicVersion)
    }

    private fun content(isPaused: Boolean) = PlayingNowNotificationContent(
        title = "Playing now",
        text = "Metronome",
        isPaused = isPaused,
        stopLabel = "Stop",
        pauseLabel = "Pause",
        resumeLabel = "Resume",
    )

    private fun build(content: PlayingNowNotificationContent): Notification {
        return playingNowNotificationBuilder(
            context = application,
            channelId = "playing_now",
            content = content,
            intents = PlayingNowNotificationIntents(content = null, stop = null, pause = null, resume = null),
        ).build()
    }
}
