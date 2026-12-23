package com.vsevolodganin.clicktrack.player

import android.os.Bundle
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.test.core.app.ApplicationProvider
import kotlin.test.AfterTest
import kotlin.test.Test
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

    @AfterTest
    fun tearDown() {
        session.release()
        player.release()
    }

    @Test
    fun `given untrusted controller when it connects then it can control playback`() {
        val controller = MediaSession.ControllerInfo.createTestOnlyControllerInfo(
            "com.example.headphones",
            1,
            1,
            MediaSession.ControllerInfo.LEGACY_CONTROLLER_VERSION,
            0,
            false,
            Bundle.EMPTY,
            true,
        )

        val commands = MediaSessionCallback.onConnectAsync(session, controller).get().availablePlayerCommands

        val playbackCommands = listOf(
            Player.COMMAND_PLAY_PAUSE,
            Player.COMMAND_STOP,
            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_NEXT,
        )
        assertTrue(playbackCommands.all(commands::contains))
    }
}
