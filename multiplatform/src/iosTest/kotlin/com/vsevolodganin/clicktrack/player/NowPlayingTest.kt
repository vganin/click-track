package com.vsevolodganin.clicktrack.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NowPlayingTest {
    private val nowPlaying = NowPlaying()
    private val infoCenter = MPNowPlayingInfoCenter.defaultCenter()

    @Test
    fun `given playing item when showing then title and running rate are published`() {
        val title = "Track"

        nowPlaying.show(title, isPaused = false)

        assertEquals(title, infoCenter.nowPlayingInfo?.get(MPMediaItemPropertyTitle))
        assertEquals(1.0, (infoCenter.nowPlayingInfo?.get(MPNowPlayingInfoPropertyPlaybackRate) as Number).toDouble())
    }

    @Test
    fun `given paused item when showing then zero rate is published`() {
        val title = "Track"

        nowPlaying.show(title, isPaused = true)

        assertEquals(0.0, (infoCenter.nowPlayingInfo?.get(MPNowPlayingInfoPropertyPlaybackRate) as Number).toDouble())
    }

    @Test
    fun `given shown item when hiding then info is cleared`() {
        nowPlaying.show("Track", isPaused = false)

        nowPlaying.hide()

        assertNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given command handling when started then remote commands are enabled`() = runTest {
        val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

        val job = backgroundScope.launch { nowPlaying.handleCommands({}, {}, {}, {}) }
        runCurrent()

        assertTrue(commandCenter.playCommand.enabled && commandCenter.pauseCommand.enabled && commandCenter.stopCommand.enabled)
        job.cancel()
    }
}
