package com.vsevolodganin.clicktrack.player

import android.os.Looper
import androidx.media3.common.Player
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Test

class MediaSessionPlayerTest : PlatformTest() {
    private val playWhenReadyChanges = mutableListOf<Boolean>()
    private val cueChanges = mutableListOf<String>()
    private var stopCount = 0

    private val player = MediaSessionPlayer(
        looper = Looper.getMainLooper(),
        onPlayWhenReadyChange = { playWhenReadyChanges += it },
        onPreviousCue = { cueChanges += "previous" },
        onNextCue = { cueChanges += "next" },
        onStop = { stopCount++ },
    )

    @Test
    fun `given no content when reading state then player is idle without commands`() {
        player.setContent(null)

        val playbackState = player.playbackState

        assertEquals(Player.STATE_IDLE, playbackState)
        assertFalse(player.isCommandAvailable(Player.COMMAND_PLAY_PAUSE))
        assertFalse(player.isCommandAvailable(Player.COMMAND_STOP))
    }

    @Test
    fun `given playing content when reading state then player is playing it`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Playing now", isPaused = false))

        val isPlaying = player.isPlaying

        assertTrue(isPlaying)
        assertEquals("Track", player.mediaMetadata.title.toString())
        assertEquals("Playing now", player.mediaMetadata.artist.toString())
    }

    @Test
    fun `given paused content when reading state then player is ready but not playing`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Playing now", isPaused = true))

        val isPlaying = player.isPlaying

        assertFalse(isPlaying)
        assertEquals(Player.STATE_READY, player.playbackState)
    }

    @Test
    fun `given playing content when pausing then pause is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Playing now", isPaused = false))

        player.pause()

        assertEquals(listOf(false), playWhenReadyChanges)
    }

    @Test
    fun `given paused content when playing then resume is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Playing now", isPaused = true))

        player.play()

        assertEquals(listOf(true), playWhenReadyChanges)
    }

    @Test
    fun `given playing content when stopping then stop is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Playing now", isPaused = false))

        player.stop()

        assertEquals(1, stopCount)
    }

    @Test
    fun `given content with cues when seeking to next then next cue is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Cue", isPaused = false, canChangeCue = true))

        player.seekToNext()

        assertEquals(listOf("next"), cueChanges)
    }

    @Test
    fun `given content with cues when seeking to previous then previous cue is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Track", subtitle = "Cue", isPaused = false, canChangeCue = true))

        player.seekToPrevious()

        assertEquals(listOf("previous"), cueChanges)
    }

    @Test
    fun `given content without cues when seeking to next then nothing is requested`() {
        player.setContent(MediaSessionPlayer.Content(title = "Metronome", subtitle = "120 BPM", isPaused = false))

        player.seekToNext()

        assertEquals(emptyList(), cueChanges)
    }

    @Test
    fun `given no content when playing then nothing is requested`() {
        player.setContent(null)

        player.play()

        assertEquals(emptyList(), playWhenReadyChanges)
    }
}
