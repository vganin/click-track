package com.vsevolodganin.clicktrack.player

import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Player
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeMark
import com.vsevolodganin.clicktrack.model.PlayableProgressTimeSource
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import org.junit.Test
import org.robolectric.Shadows.shadowOf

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
    fun `given track at a position when reading state then player reports it with the duration`() {
        player.setContent(TRACK_CONTENT.copy(isPaused = true))
        player.setProgress(PlayProgress(4.seconds, isPaused = true))

        val position = player.currentPosition

        assertEquals(4_000, position)
        assertEquals(30_000, player.duration)
    }

    @Test
    fun `given playing track when time passes then position advances without an update`() {
        val startedAt = PlayableProgressTimeSource.markNow() - 5.seconds
        player.setContent(TRACK_CONTENT)
        player.setProgress(PlayProgress(4.seconds, emissionTime = startedAt as PlayableProgressTimeMark))

        val position = player.currentPosition

        assertTrue(position in 9_000..10_000)
    }

    @Test
    fun `given playing track past its end when reading position then it stops at the duration`() {
        player.setContent(TRACK_CONTENT.copy(isPaused = true))
        player.setProgress(PlayProgress(31.seconds, isPaused = true))

        val position = player.currentPosition

        assertEquals(30_000, position)
    }

    @Test
    fun `given track at its end when it loops then listeners are told that position jumped to the start`() {
        val positions = mutableListOf<Long>()
        player.setContent(TRACK_CONTENT)
        player.setProgress(PlayProgress(30.seconds))
        player.addListener(
            object : Player.Listener {
                override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
                    positions += new.positionMs
                }
            },
        )

        player.setProgress(PlayProgress(0.seconds))
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, positions.size)
        assertTrue(positions.single() < 1_000)
    }

    @Test
    fun `given track when its tempo changes then duration is updated`() {
        player.setContent(TRACK_CONTENT)

        player.setContent(TRACK_CONTENT.copy(duration = 25.seconds))

        assertEquals(25_000, player.duration)
    }

    @Test
    fun `given track when reading commands then position can not be changed`() {
        player.setContent(TRACK_CONTENT.copy(canChangeCue = true))

        val canSeek = player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)

        assertFalse(canSeek)
        assertFalse(player.isCurrentMediaItemSeekable)
    }

    @Test
    fun `given content without duration when reading state then duration is unknown and position stays at the start`() {
        player.setContent(MediaSessionPlayer.Content(title = "Metronome", subtitle = "120 BPM", isPaused = true))
        player.setProgress(PlayProgress(4.seconds, isPaused = true))

        val duration = player.duration

        assertEquals(C.TIME_UNSET, duration)
        assertEquals(0, player.currentPosition)
    }

    @Test
    fun `given no content when playing then nothing is requested`() {
        player.setContent(null)

        player.play()

        assertEquals(emptyList(), playWhenReadyChanges)
    }

    private companion object {
        val TRACK_CONTENT = MediaSessionPlayer.Content(title = "Track", subtitle = "Cue", isPaused = false, duration = 30.seconds)
    }
}
