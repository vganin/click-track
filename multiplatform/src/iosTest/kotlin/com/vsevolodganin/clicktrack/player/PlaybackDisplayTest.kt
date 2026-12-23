package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.FakePlaybackActivity
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import platform.MediaPlayer.MPNowPlayingInfoCenter

class PlaybackDisplayTest {
    private val nowPlaying = NowPlaying()
    private val infoCenter = MPNowPlayingInfoCenter.defaultCenter()

    private val content = NowPlayingContent(
        id = ClickTrackId.Builtin.Metronome,
        title = "Metronome",
        subtitle = "120 BPM, 4/4",
        isPaused = false,
        artwork = TempoArtwork(120.bpm, caption = "BPM, 4/4", strip = null),
        track = null,
    )
    private val activityState = PlaybackActivityState(
        bpm = 120,
        trackName = null,
        title = "Metronome",
        caption = "BPM, 4/4",
        isPaused = false,
        buttons = listOf(PlayingNowButton(PlayingNowAction.PAUSE, "Pause")),
        staleToggleLabel = "Play or pause",
        tempoStep = 5,
        url = "clicktrack://metronome",
        track = null,
    )

    @AfterTest
    fun tearDown() = nowPlaying.hide()

    @Test
    fun `given available activity when showing then only the activity is shown`() {
        val activity = FakePlaybackActivity()

        PlaybackDisplay(nowPlaying, activity).show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        assertEquals(activityState, activity.shown)
        assertNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given unavailable activity when showing then only the player is shown`() {
        val activity = FakePlaybackActivity(isAvailable = false)

        PlaybackDisplay(nowPlaying, activity).show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        assertNull(activity.shown)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given rejected activity when showing again then the player stays and the activity is not retried`() {
        val activity = FakePlaybackActivity(isAccepted = false)
        val display = PlaybackDisplay(nowPlaying, activity)
        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        assertEquals(1, activity.showCount)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given shown activity when activities get disabled then the player replaces it`() {
        val activity = FakePlaybackActivity()
        val display = PlaybackDisplay(nowPlaying, activity)
        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)
        activity.onAvailabilityChange(false)

        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        assertNull(activity.shown)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given player chosen when showing then only the player is shown`() {
        val activity = FakePlaybackActivity()

        PlaybackDisplay(nowPlaying, activity).show(content, activityState, PlaybackControls.PLAYER, isMixingWithOthers = false)

        assertNull(activity.shown)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given both chosen when showing then both are shown`() {
        val activity = FakePlaybackActivity()

        PlaybackDisplay(nowPlaying, activity).show(content, activityState, PlaybackControls.BOTH, isMixingWithOthers = false)

        assertEquals(activityState, activity.shown)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given player chosen when audio mixes with others then only the activity is shown`() {
        val activity = FakePlaybackActivity()

        PlaybackDisplay(nowPlaying, activity).show(content, activityState, PlaybackControls.PLAYER, isMixingWithOthers = true)

        assertEquals(activityState, activity.shown)
        assertNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given shown activity when player gets chosen then the player replaces it`() {
        val activity = FakePlaybackActivity()
        val display = PlaybackDisplay(nowPlaying, activity)
        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        display.show(content, activityState, PlaybackControls.PLAYER, isMixingWithOthers = false)

        assertNull(activity.shown)
        assertNotNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given shown player when activity gets chosen then the activity replaces it`() {
        val activity = FakePlaybackActivity()
        val display = PlaybackDisplay(nowPlaying, activity)
        display.show(content, activityState, PlaybackControls.PLAYER, isMixingWithOthers = false)

        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        assertEquals(activityState, activity.shown)
        assertNull(infoCenter.nowPlayingInfo)
    }

    @Test
    fun `given shown activity when hiding then nothing is shown`() {
        val activity = FakePlaybackActivity()
        val display = PlaybackDisplay(nowPlaying, activity)
        display.show(content, activityState, PlaybackControls.NOTIFICATION, isMixingWithOthers = false)

        display.hide()

        assertNull(activity.shown)
        assertNull(infoCenter.nowPlayingInfo)
    }
}
