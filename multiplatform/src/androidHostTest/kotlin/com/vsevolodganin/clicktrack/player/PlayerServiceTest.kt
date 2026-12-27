package com.vsevolodganin.clicktrack.player

import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.vsevolodganin.clicktrack.MainApplication
import com.vsevolodganin.clicktrack.applicationComponent
import com.vsevolodganin.clicktrack.di.module.FirebaseModule
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.awaitOnMainLooper
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@Config(application = MainApplication::class)
class PlayerServiceTest : PlatformTest() {
    private val application = ApplicationProvider.getApplicationContext<MainApplication>()
    private val playingNow = application.applicationComponent.playingNow
    private val controller = Robolectric.buildService(PlayerService::class.java, PlayerService.startMetronomeIntent(application))

    @BeforeTest
    fun setUp() {
        mockkObject(FirebaseModule)
        every { FirebaseModule.provideCrashlytics() } returns mockk(relaxed = true)
    }

    @AfterTest
    fun tearDown() = unmockkObject(FirebaseModule)

    @Test
    fun `given closed app when starting the metronome then the service is in the foreground at once and plays`() {
        controller.create().startCommand(0, 1)

        assertNotNull(shadowOf(controller.get()).lastForegroundNotification)
        repeat(20) {
            Thread.sleep(20)
            awaitOnMainLooper { true }
        }
        assertEquals(PlayingNow.Item(ClickTrackId.Builtin.Metronome, isPaused = false), playingNow.item.value)
        controller.destroy()
        assertNull(playingNow.item.value)
    }

    @Test
    fun `given refused audio focus when starting the metronome then the service leaves the foreground`() {
        shadowOf(application.getSystemService(AudioManager::class.java)).setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)

        controller.create().startCommand(0, 1)

        awaitOnMainLooper { shadowOf(controller.get()).isForegroundStopped }
        assertTrue(shadowOf(controller.get()).notificationShouldRemoved)
        assertNull(playingNow.item.value)
        controller.destroy()
    }
}
