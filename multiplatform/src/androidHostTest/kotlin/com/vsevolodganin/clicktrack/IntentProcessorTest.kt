package com.vsevolodganin.clicktrack

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.mutableScreenStackOf
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.Test

class IntentProcessorTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val intentFactory = IntentFactory(application)
    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About))
    private val processor = IntentProcessor(navigation.navigation, mutableScreenStackOf(ScreenConfiguration.ClickTrackList))

    @Test
    fun `given click track intent when processing then play screen is shown over root`() {
        val intent = intentFactory.navigateClickTrack(ClickTrackId.Database(4))

        processor.process(intent)

        assertEquals(
            listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.PlayClickTrack(ClickTrackId.Database(4))),
            navigation.stack,
        )
    }

    @Test
    fun `given polyrhythms intent when processing then polyrhythms screen is shown over root`() {
        val intent = intentFactory.navigatePolyrhythms()

        processor.process(intent)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Polyrhythms), navigation.stack)
    }

    @Test
    fun `given metronome id when building navigation intent then metronome screen is shown on processing`() {
        val intent = intentFactory.navigate(ClickTrackId.Builtin.Metronome)!!

        processor.process(intent)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Metronome), navigation.stack)
    }

    @Test
    fun `given database id when building navigation intent then it targets main activity`() {
        val id = ClickTrackId.Database(4)

        val intent = intentFactory.navigate(id)!!

        assertEquals(MainActivity::class.java.name, intent.component?.className)
        assertEquals(Intent.ACTION_VIEW, intent.action)
    }

    @Test
    fun `given intents to different places when making pending intents then they are kept apart`() {
        val intents = listOf(
            intentFactory.navigateClickTrack(ClickTrackId.Database(4)),
            intentFactory.navigateClickTrack(ClickTrackId.Database(5)),
            intentFactory.navigateMetronome(),
            intentFactory.navigatePolyrhythms(),
        )

        val pendingIntents = intents.map { PendingIntent.getActivity(application, 0, it, PendingIntent.FLAG_IMMUTABLE) }

        assertEquals(intents.size, pendingIntents.toSet().size)
    }

    @Test
    fun `given sounds test id when building navigation intent then there is none`() {
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(1))

        val intent = intentFactory.navigate(id)

        assertNull(intent)
    }

    @Test
    fun `given click track intent without id when processing then it fails`() {
        val intent = intentFactory.navigateClickTrack(ClickTrackId.Database(4)).apply { removeExtra("click_track_id") }

        assertFailsWith<IllegalArgumentException> { processor.process(intent) }
    }

    @Test
    fun `given unrelated intents when processing then navigation is unchanged`() {
        val intents = listOf(Intent(Intent.ACTION_MAIN), Intent(Intent.ACTION_VIEW).putExtra("destination", "unknown"))

        intents.forEach(processor::process)

        assertEquals(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.About), navigation.stack)
    }
}
