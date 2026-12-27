package com.vsevolodganin.clicktrack.widget

import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.IntentFactory
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.player.PlayerService
import com.vsevolodganin.clicktrack.player.PlayingNow
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.robolectric.Shadows.shadowOf

class PlaybackWidgetTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val preferences = TestUserPreferences().repository
    private val playingNow = PlayingNow()
    private val widget = PlaybackWidget(application, preferences, playingNow, IntentFactory(application))
    private val widgetManager = shadowOf(AppWidgetManager.getInstance(application))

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
        val content = metronomeWidgetContent(120.bpm, TimeSignature(4, 4), playingNow = null)

        val view = playbackWidgetView(application, content, PlaybackWidgetSize.MEDIUM, intents = null).apply(application, null)

        assertEquals("Slower by 5", view.findViewById<View>(R.id.widget_slower).contentDescription)
        assertEquals("Faster by 5", view.findViewById<View>(R.id.widget_faster).contentDescription)
    }

    @Test
    fun `given playing metronome when updating then it can be stopped`() = runBlocking {
        playingNow.set(PlayingNow.Item(ClickTrackId.Builtin.Metronome, isPaused = false))

        widget.update()

        assertEquals("Stop", description(R.id.widget_play))
    }

    @Test
    fun `given paused metronome when creating content then it can be resumed`() = runBlocking {
        val item = PlayingNow.Item(ClickTrackId.Builtin.Metronome, isPaused = true)

        val content = metronomeWidgetContent(120.bpm, TimeSignature(7, 8), item)

        assertEquals(PlaybackWidgetAction.RESUME, content.play.action)
        assertEquals("7/8", content.text)
    }

    @Test
    fun `given another item playing when creating content then the metronome can be started`() = runBlocking {
        val item = PlayingNow.Item(TwoLayerPolyrhythmId, isPaused = false)

        val content = metronomeWidgetContent(120.bpm, TimeSignature(4, 4), item)

        assertEquals(PlaybackWidgetAction.START_METRONOME, content.play.action)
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
        playingNow.set(PlayingNow.Item(ClickTrackId.Builtin.Metronome, isPaused = false))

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
        val sizes = listOf(100 to 40, 160 to 200, 300 to 80, 300 to 160)

        val chosen = sizes.map { (width, height) -> PlaybackWidgetSize.fitting(width, height) }

        assertEquals(
            listOf(PlaybackWidgetSize.SMALL, PlaybackWidgetSize.SMALL, PlaybackWidgetSize.MEDIUM, PlaybackWidgetSize.LARGE),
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
