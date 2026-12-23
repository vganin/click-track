package com.vsevolodganin.clicktrack.player

import android.app.Application
import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class MediaSessionCallbackTest {
    private val player = MediaSessionPlayer(
        looper = Looper.getMainLooper(),
        onPlayWhenReadyChange = {},
        onPreviousCue = {},
        onNextCue = {},
        onStop = {},
    )
    private val session = MediaSession.Builder(ApplicationProvider.getApplicationContext(), player).build()
    private val tempoChanges = mutableListOf<Int>()
    private val callback = MediaSessionCallback(onTempoChange = { tempoChanges += it })

    @AfterTest
    fun tearDown() {
        session.release()
        player.release()
    }

    @Test
    fun `given untrusted controller when it connects then it can control playback`() {
        val controller = controller(HEADPHONES_PACKAGE, isTrusted = false)

        val commands = callback.onConnectAsync(session, controller).get().availablePlayerCommands

        val playbackCommands = listOf(
            Player.COMMAND_PLAY_PAUSE,
            Player.COMMAND_STOP,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_NEXT,
        )
        assertTrue(playbackCommands.all(commands::contains))
    }

    @Test
    fun `given untrusted controller when it connects then it cannot change tempo`() {
        val controller = controller(HEADPHONES_PACKAGE, isTrusted = false)

        val commands = callback.onConnectAsync(session, controller).get().availableSessionCommands

        assertFalse(commands.contains(SLOWER_COMMAND))
        assertFalse(commands.contains(FASTER_COMMAND))
    }

    @Test
    fun `given media notification controller when it connects then it can change tempo`() {
        val controller = controller(
            packageName = ApplicationProvider.getApplicationContext<Application>().packageName,
            isTrusted = true,
            version = 1,
            hints = Bundle().apply { putBoolean(MediaController.KEY_MEDIA_NOTIFICATION_CONTROLLER_FLAG, true) },
        )

        val commands = callback.onConnectAsync(session, controller).get().availableSessionCommands

        assertTrue(commands.contains(SLOWER_COMMAND))
        assertTrue(commands.contains(FASTER_COMMAND))
    }

    @Test
    fun `given slower command when handling it then tempo goes down by a step`() {
        val controller = controller(HEADPHONES_PACKAGE, isTrusted = true)

        callback.onCustomCommand(session, controller, SLOWER_COMMAND, Bundle.EMPTY)

        assertEquals(listOf(-PLAYING_NOW_TEMPO_STEP), tempoChanges)
    }

    @Test
    fun `given faster command when handling it then tempo goes up by a step`() {
        val controller = controller(HEADPHONES_PACKAGE, isTrusted = true)

        callback.onCustomCommand(session, controller, FASTER_COMMAND, Bundle.EMPTY)

        assertEquals(listOf(PLAYING_NOW_TEMPO_STEP), tempoChanges)
    }

    private fun controller(
        packageName: String,
        isTrusted: Boolean,
        version: Int = MediaSession.ControllerInfo.LEGACY_CONTROLLER_VERSION,
        hints: Bundle = Bundle.EMPTY,
    ): MediaSession.ControllerInfo {
        return MediaSession.ControllerInfo.createTestOnlyControllerInfo(packageName, 1, 1, version, 0, isTrusted, hints, true)
    }

    private companion object {
        const val HEADPHONES_PACKAGE = "com.example.headphones"
    }
}
