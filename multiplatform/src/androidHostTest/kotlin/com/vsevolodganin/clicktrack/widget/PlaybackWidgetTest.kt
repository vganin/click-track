package com.vsevolodganin.clicktrack.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.player.PlayerService
import com.vsevolodganin.clicktrack.player.PlayingNow
import com.vsevolodganin.clicktrack.player.PlayingNowItem
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class PlaybackWidgetTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val preferences = TestUserPreferences().repository
    private val playingNow = PlayingNow()
    private val widget = PlaybackWidget(application, preferences, playingNow, IntentFactory(application))
    private val widgetManager = shadowOf(AppWidgetManager.getInstance(application))

    private val trackItem = PlayingNowItem.Track(
        id = ClickTrackId.Database(1),
        clickTrack = ClickTrack(
            name = "Track",
            cues = listOf(
                Cue(name = "Verse", bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Beats(3)),
                Cue(bpm = 120.bpm, timeSignature = TimeSignature(5, 4), duration = CueDuration.Beats(5)),
            ),
            loop = false,
            tempoOffset = BeatsPerMinuteOffset(10),
        ),
        cueIndex = 0,
        isPaused = false,
    )

    init {
        val info = AppWidgetProviderInfo().apply { provider = ComponentName(application, PlaybackWidgetProvider::class.java) }
        widgetManager.addBoundWidget(WIDGET_ID, info)
    }

    @Test
    fun `given nothing playing when updating then the metronome can be started`() = runBlocking {
        preferences.metronomeBpm.value = 90.bpm

        widget.update()

        assertEquals("90", tempo())
        assertEquals("Play", description(R.id.widget_play))
    }

    @Test
    fun `given metronome when showing the medium size then its tempo can be changed`() = runBlocking {
        val content = metronomeWidgetContent(120.bpm, TimeSignature(4, 4), item = null)

        val view = playbackWidgetView(application, content, PlaybackWidgetSize.MEDIUM, intents = null).apply(application, null)

        assertEquals("Slower by 5", view.findViewById<View>(R.id.widget_previous).contentDescription)
        assertEquals("Faster by 5", view.findViewById<View>(R.id.widget_next).contentDescription)
    }

    @Test
    fun `given playing metronome when updating then it can be stopped`() = runBlocking {
        playingNow.set(PlayingNowItem.Metronome(isPaused = false))

        widget.update()

        assertEquals("Stop", description(R.id.widget_play))
    }

    @Test
    fun `given paused metronome when creating content then it can be resumed`() = runBlocking {
        val item = PlayingNowItem.Metronome(isPaused = true)

        val content = metronomeWidgetContent(120.bpm, TimeSignature(7, 8), item)

        assertEquals(PlaybackWidgetAction.RESUME, content.play.action)
        assertEquals("7/8", content.text)
    }

    @Test
    fun `given playing polyrhythm when changing tempo then the metronome keeps its own`() = runBlocking {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4)
        playingNow.set(PlayingNowItem.Polyrhythm(isPaused = false))

        widget.perform(PlaybackWidgetAction.SLOWER)

        assertEquals(75.bpm, preferences.polyrhythm.value.bpm)
        assertEquals(120.bpm, preferences.metronomeBpm.value)
        assertEquals("75", tempo())
    }

    @Test
    fun `given playing click track when updating then it shows the current tempo and can be paused`() = runBlocking {
        playingNow.set(trackItem)

        widget.update()

        assertEquals("70", tempo())
        assertEquals("Pause", description(R.id.widget_play))
    }

    @Test
    fun `given playing click track when changing tempo then nothing changes`() = runBlocking {
        playingNow.set(trackItem)

        widget.perform(PlaybackWidgetAction.FASTER)

        assertEquals(120.bpm, preferences.metronomeBpm.value)
    }

    @Test
    fun `given playing click track when showing the medium size then the tempo is next to the cue`() = runBlocking {
        val content = clickTrackWidgetContent(trackItem)

        val view = playbackWidgetView(application, content, PlaybackWidgetSize.MEDIUM, intents = null).apply(application, null)

        assertEquals("Track", view.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals("70 BPM, Verse", view.findViewById<TextView>(R.id.widget_text).text.toString())
        assertFalse(view.findViewById<View>(R.id.widget_tempo_group).isVisible)
        assertEquals("Next cue", view.findViewById<View>(R.id.widget_next).contentDescription)
    }

    @Test
    fun `given medium size when the widget gets wider then the title is shown again`() = runBlocking {
        val content = metronomeWidgetContent(120.bpm, TimeSignature(4, 4), item = null)
        val view = playbackWidgetView(application, content, PlaybackWidgetSize.MEDIUM, intents = null).apply(application, null)

        playbackWidgetView(application, content, PlaybackWidgetSize.WIDE, intents = null).reapply(application, view)

        assertTrue(view.findViewById<View>(R.id.widget_text_group).isVisible)
    }

    @Test
    fun `given click track in medium size when the widget gets wider then the tempo is shown again`() = runBlocking {
        val content = clickTrackWidgetContent(trackItem)
        val view = playbackWidgetView(application, content, PlaybackWidgetSize.MEDIUM, intents = null).apply(application, null)

        playbackWidgetView(application, content, PlaybackWidgetSize.WIDE, intents = null).reapply(application, view)

        assertTrue(view.findViewById<View>(R.id.widget_tempo_group).isVisible)
    }

    @Test
    fun `given playing click track when showing the tall size then its shape and next cue are shown`() = runBlocking {
        val content = clickTrackWidgetContent(trackItem)

        val view = playbackWidgetView(application, content, PlaybackWidgetSize.TALL, intents = null).apply(application, null)

        assertEquals("Then Cue 2, 130 BPM, 5/4", view.findViewById<TextView>(R.id.widget_next_cue).text.toString())
        assertTrue(view.findViewById<View>(R.id.widget_strip).isVisible)
        assertTrue(view.findViewById<View>(R.id.widget_stop).isVisible)
    }

    @Test
    fun `given metronome when showing the tall size then the click track parts are hidden`() = runBlocking {
        val content = metronomeWidgetContent(120.bpm, TimeSignature(4, 4), item = null)

        val view = playbackWidgetView(application, content, PlaybackWidgetSize.TALL, intents = null).apply(application, null)

        assertFalse(view.findViewById<View>(R.id.widget_next_cue).isVisible)
        assertFalse(view.findViewById<View>(R.id.widget_strip).isVisible)
        assertFalse(view.findViewById<View>(R.id.widget_stop).isVisible)
    }

    @Test
    fun `given started widget when tempo changes in the app then the widget shows it`() {
        widget.start()

        preferences.metronomeBpm.value = 77.bpm

        awaitOnMainLooper { widgetManager.getViewFor(WIDGET_ID) != null && tempo() == "77" }
    }

    @Test
    fun `given widget when changing tempo then it is stored and shown`() = runBlocking {
        widget.perform(PlaybackWidgetAction.FASTER)

        assertEquals(125.bpm, preferences.metronomeBpm.value)
        assertEquals("125", tempo())
    }

    @Test
    fun `given playing metronome when stopping then the player is asked to stop`() = runBlocking {
        playingNow.set(PlayingNowItem.Metronome(isPaused = false))

        widget.perform(PlaybackWidgetAction.STOP)

        assertEquals(ComponentName(application, PlayerService::class.java), shadowOf(application).nextStartedService?.component)
    }

    @Test
    fun `given outdated widget when stopping then the player is not started and the widget is refreshed`() = runBlocking {
        widget.perform(PlaybackWidgetAction.STOP)

        assertNull(shadowOf(application).nextStartedService)
        assertEquals("Play", description(R.id.widget_play))
    }

    @Test
    fun `given idle metronome when tapping play then the player starts in the foreground`() = runBlocking {
        widget.update()

        view().findViewById<View>(R.id.widget_play).performClick()

        val intent = assertNotNull(shadowOf(application).nextStartedService)
        assertEquals(PlayerService.startMetronomeIntent(application).action, intent.action)
    }

    @Test
    fun `given widget sizes when choosing layout then the largest fitting one is used`() {
        val sizes = listOf(100 to 40, 160 to 200, 300 to 80, 360 to 80, 300 to 160, 300 to 200)

        val chosen = sizes.map { (width, height) -> PlaybackWidgetSize.fitting(width, height) }

        assertEquals(
            listOf(
                PlaybackWidgetSize.SMALL,
                PlaybackWidgetSize.SMALL,
                PlaybackWidgetSize.MEDIUM,
                PlaybackWidgetSize.WIDE,
                PlaybackWidgetSize.LARGE,
                PlaybackWidgetSize.TALL,
            ),
            chosen,
        )
    }

    private fun view(): View = widgetManager.getViewFor(WIDGET_ID)

    private fun tempo() = view().findViewById<TextView>(R.id.widget_tempo).text.toString()

    private fun description(id: Int) = view().findViewById<View>(id).contentDescription

    private companion object {
        const val WIDGET_ID = 1
    }
}
