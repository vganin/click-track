package com.vsevolodganin.clicktrack.player

import android.app.Application
import android.app.Notification
import android.media.session.MediaSession
import android.os.Build
import android.view.View
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.metronome.metronomeClickTrack
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.robolectric.annotation.Config

class PlayingNowNotificationTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    private val clickTrack = ClickTrack(
        name = "Track",
        cues = listOf(
            Cue(name = "Verse", bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Beats(3)),
            Cue(bpm = 120.bpm, timeSignature = TimeSignature(5, 4), duration = CueDuration.Beats(5)),
        ),
        loop = false,
        tempoOffset = BeatsPerMinuteOffset(10),
    )

    @Test
    fun `given playing content when building notification then it is a red colorized media notification without session`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val notification = build(content)

        assertEquals(
            Notification.DecoratedMediaCustomViewStyle::class.java.name,
            notification.extras.getString(Notification.EXTRA_TEMPLATE),
        )
        assertFalse(notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_COLORIZED))
        assertNull(notification.getLargeIcon())
        assertEquals(ResourcesCompat.getColor(application.resources, R.color.blood_red, null), notification.color)
        assertNull(notification.publicVersion)
    }

    @Test
    fun `given system player when building notification then it carries the session and is not colorized`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val notification = buildPlayer(content)

        assertEquals(Notification.MediaStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
        assertTrue(notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION))
        assertFalse(notification.extras.getBoolean(Notification.EXTRA_COLORIZED))
        assertNotNull(notification.getLargeIcon())
        assertEquals(listOf("Previous cue", "Pause", "Next cue", "Stop"), notification.actions.map { it.title.toString() })
    }

    @Test
    fun `given polyrhythm in system player when building notification then its tempo can be changed`() = runTest {
        val content = polyrhythmNotificationContent(TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4), isPaused = false)

        val notification = buildPlayer(content)

        assertEquals(listOf("Slower by 5", "Pause", "Faster by 5", "Stop"), notification.actions.map { it.title.toString() })
        assertEquals(listOf(1, 3), notification.extras.getIntArray(Notification.EXTRA_COMPACT_ACTIONS)?.toList())
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun `given android without colorized notifications when building notification then it has no custom view`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val notification = build(content)

        assertEquals(Notification.MediaStyle::class.java.name, notification.extras.getString(Notification.EXTRA_TEMPLATE))
        assertEquals("Verse, 70 BPM, 3/4", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test
    fun `given playing click track when building notification then it can be moved between cues and paused and stopped`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val notification = build(content)

        assertEquals(listOf("Previous cue", "Pause", "Next cue", "Stop"), notification.actions.map { it.title.toString() })
        assertEquals(
            listOf(
                R.drawable.ic_notification_previous,
                R.drawable.ic_notification_pause,
                R.drawable.ic_notification_next,
                R.drawable.ic_notification_stop,
            ),
            notification.actions.map { it.getIcon().resId },
        )
        assertEquals(listOf(1, 3), notification.extras.getIntArray(Notification.EXTRA_COMPACT_ACTIONS)?.toList())
    }

    @Test
    fun `given paused click track when building notification then it says so and can be resumed`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = true)

        val notification = build(content)

        assertEquals("Paused", notification.extras.getCharSequence(Notification.EXTRA_SUB_TEXT).toString())
        assertEquals("Resume", notification.actions[1].title.toString())
        assertEquals(R.drawable.ic_notification_play, notification.actions[1].getIcon().resId)
        assertEquals(listOf(1, 3), notification.extras.getIntArray(Notification.EXTRA_COMPACT_ACTIONS)?.toList())
    }

    @Test
    fun `given playing click track when building collapsed view then only name and current cue are shown`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val view = inflate(content, isExpanded = false)

        assertEquals("Track", view.findViewById<TextView>(R.id.notification_title).text.toString())
        assertEquals("Verse, 70 BPM, 3/4", view.findViewById<TextView>(R.id.notification_text).text.toString())
        assertFalse(view.findViewById<View>(R.id.notification_next).isVisible)
        assertFalse(view.findViewById<View>(R.id.notification_strip).isVisible)
    }

    @Test
    fun `given playing click track when building expanded view then next cue and track shape are shown`() = runTest {
        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false)

        val view = inflate(content, isExpanded = true)

        assertEquals("Then Cue 2, 130 BPM, 5/4", view.findViewById<TextView>(R.id.notification_next).text.toString())
        assertTrue(view.findViewById<View>(R.id.notification_strip).isVisible)
    }

    @Test
    fun `given last cue when creating content then end of the track comes next`() = runTest {
        val cueIndex = 1

        val content = clickTrackNotificationContent(clickTrack, cueIndex, isPaused = false)

        assertEquals("Then the end of the track", content.next)
    }

    @Test
    fun `given repeated cue when creating content then the same cue comes next`() = runTest {
        val repeating = clickTrack.copy(section = CueSection(0, 0))

        val content = clickTrackNotificationContent(repeating, cueIndex = 0, isPaused = false)

        assertEquals("Then Verse, 70 BPM, 3/4", content.next)
    }

    @Test
    fun `given held vamp when creating content then it says that the cue repeats before the next one`() = runTest {
        val isHeld = true

        val content = clickTrackNotificationContent(clickTrack, cueIndex = 0, isPaused = false, isHeld = isHeld)

        assertEquals("Repeats, then Cue 2, 130 BPM, 5/4", content.next)
    }

    @Test
    fun `given held vamp in the last cue when creating content then the end of the track comes after it`() = runTest {
        val isHeld = true

        val content = clickTrackNotificationContent(clickTrack, cueIndex = 1, isPaused = false, isHeld = isHeld)

        assertEquals("Repeats, then the end of the track", content.next)
    }

    @Test
    fun `given last cue of looped track when creating content then first cue comes next`() = runTest {
        val cueIndex = 1

        val content = clickTrackNotificationContent(clickTrack.copy(loop = true), cueIndex, isPaused = false)

        assertEquals("Then Verse, 70 BPM, 3/4", content.next)
    }

    @Test
    fun `given metronome when creating content then its tempo can be changed`() = runTest {
        val metronome = metronomeClickTrack(
            name = "Metronome",
            bpm = 90.bpm,
            pattern = NotePattern.STRAIGHT_X1,
            timeSignature = TimeSignature(4, 4),
            accents = emptyList(),
        )

        val content = metronomeNotificationContent(metronome, isPaused = false)

        assertEquals("Metronome", content.title)
        assertEquals("90 BPM, 4/4", content.text)
        assertEquals(listOf("Slower by 5", "Pause", "Faster by 5", "Stop"), content.buttons.map { it.label })
    }

    @Test
    fun `given polyrhythm when creating content then its layers and tempo are shown`() = runTest {
        val polyrhythm = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4)

        val content = polyrhythmNotificationContent(polyrhythm, isPaused = true)

        assertEquals("Polyrhythm 3 against 4", content.title)
        assertEquals("80 BPM", content.text)
        assertEquals(listOf("Slower by 5", "Resume", "Faster by 5", "Stop"), content.buttons.map { it.label })
        assertTrue(content.isPaused)
    }

    private fun build(content: PlayingNowNotificationContent): Notification {
        return playingNowNotificationBuilder(
            context = application,
            channelId = "playing_now",
            content = content,
            contentIntent = null,
            actionIntents = emptyMap(),
        ).build()
    }

    private fun buildPlayer(content: PlayingNowNotificationContent): Notification {
        return playerNotificationBuilder(
            context = application,
            channelId = "playing_now",
            content = content,
            contentIntent = null,
            actionIntents = emptyMap(),
            sessionToken = MediaSession(application, "test").sessionToken,
            artwork = content.artwork.toBitmap(side = 64),
        ).build()
    }

    private fun inflate(content: PlayingNowNotificationContent, isExpanded: Boolean): View {
        return playingNowNotificationView(application, content, isExpanded).apply(application, null)
    }
}
