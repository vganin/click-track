package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGSizeMake
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter

@OptIn(ExperimentalForeignApi::class)
class NowPlayingTest {
    private val nowPlaying = NowPlaying().apply { setCommandHandler(NoOpCommandHandler) }
    private val infoCenter = MPNowPlayingInfoCenter.defaultCenter()

    private object NoOpCommandHandler : NowPlaying.CommandHandler {
        override fun onPlay() = Unit

        override fun onPause() = Unit

        override fun onTogglePlayPause() = Unit

        override fun onStop() = Unit

        override fun onPreviousCue() = Unit

        override fun onNextCue() = Unit

        override fun onSeek(position: Duration) = Unit
    }

    private fun content(isPaused: Boolean, track: NowPlayingContent.Track? = null) = NowPlayingContent(
        id = ClickTrackId.Database(1),
        title = "Track",
        subtitle = "Verse, 120 BPM, 4/4",
        isPaused = isPaused,
        artwork = TempoArtwork(120.bpm, caption = "BPM, 4/4", strip = null),
        track = track,
    )

    @Test
    fun `given playing item when showing then title and running rate are published`() {
        val content = content(isPaused = false)

        nowPlaying.show(content)

        assertEquals(content.title, infoCenter.nowPlayingInfo?.get(MPMediaItemPropertyTitle))
        assertEquals(1.0, (infoCenter.nowPlayingInfo?.get(MPNowPlayingInfoPropertyPlaybackRate) as Number).toDouble())
    }

    @Test
    fun `given paused item when showing then zero rate is published`() {
        val content = content(isPaused = true)

        nowPlaying.show(content)

        assertEquals(0.0, (infoCenter.nowPlayingInfo?.get(MPNowPlayingInfoPropertyPlaybackRate) as Number).toDouble())
    }

    @Test
    fun `given shown item when hiding then info is cleared`() {
        nowPlaying.show(content(isPaused = false))

        nowPlaying.hide()

        assertNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given command handler when showing then remote commands are enabled`() {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        nowPlaying.show(content(isPaused = false))

        assertTrue(commandCenter.playCommand.enabled && commandCenter.pauseCommand.enabled && commandCenter.stopCommand.enabled)
    }

    @Test
    fun `given shown item when hiding then remote commands are disabled`() {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()
        nowPlaying.show(content(isPaused = false))

        nowPlaying.hide()

        assertFalse(
            commandCenter.playCommand.enabled || commandCenter.togglePlayPauseCommand.enabled || commandCenter.nextTrackCommand.enabled,
        )
    }

    @Test
    fun `given track in its last cue when showing then position is published and only the next cue is disabled`() {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()
        val track = NowPlayingContent.Track(
            duration = 30.seconds,
            position = 15.seconds,
            cueIndex = 1,
            hasNextCue = false,
            cueName = "Bridge",
            nextLabel = "Then the end of the track",
            cueDuration = 20.seconds,
            cueRemaining = 15.seconds,
        )

        nowPlaying.show(content(isPaused = false, track = track))

        assertEquals(15.0, (infoCenter.nowPlayingInfo?.get(MPNowPlayingInfoPropertyElapsedPlaybackTime) as Number).toDouble())
        assertTrue(commandCenter.previousTrackCommand.enabled)
        assertFalse(commandCenter.nextTrackCommand.enabled)
    }

    @Test
    fun `given three digit tempo when drawing artwork then image has the requested size`() {
        val artwork = TempoArtwork(300.bpm, caption = "BPM, 4/4", strip = null)

        val image = artwork.image(CGSizeMake(200.0, 200.0))

        assertEquals(200.0, image.size.useContents { width })
    }
}
