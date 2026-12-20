package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.player.PlayableContentProvider
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json

class PlaybackFeedbackImplTest {
    private val preferences = TestUserPreferences().repository
    private val player = FakePlayerServiceAccess()
    private val feedback = PlaybackFeedbackImpl(
        playerServiceAccess = player,
        playableContentProvider = PlayableContentProvider(
            ClickTrackRepository(createTestDatabase(), Json),
            preferences,
            TestStringResolver(),
        ),
        userPreferences = preferences,
    )

    @Test
    fun `given keep screen on enabled when something plays then screen is kept on`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(0.seconds))

        val keepScreenOn = feedback.keepScreenOn.awaitValue { true }

        assertEquals(true, keepScreenOn)
    }

    @Test
    fun `given keep screen on enabled when playback is paused then screen is not kept on`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(0.seconds, isPaused = true))

        val keepScreenOn = feedback.keepScreenOn.awaitValue { true }

        assertEquals(false, keepScreenOn)
    }

    @Test
    fun `given keep screen on disabled when something plays then screen is not kept on`() = runTest {
        preferences.keepScreenOn.value = false
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(0.seconds))

        val keepScreenOn = feedback.keepScreenOn.awaitValue { true }

        assertEquals(false, keepScreenOn)
    }

    @Test
    fun `given vibration enabled when metronome approaches a weak beat then weak beat feedback is emitted`() = runTest {
        preferences.vibrateOnBeat.value = true
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(250.milliseconds))

        val event = feedback.beats.awaitValue { true }

        assertEquals(BeatFeedbackEvent(isStrong = false, settings = BeatFeedbackSettings(flash = false, vibrate = true)), event)
    }

    @Test
    fun `given flash enabled when metronome approaches the downbeat then strong beat feedback is emitted`() = runTest {
        preferences.flashOnBeat.value = true
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(1750.milliseconds))

        val event = feedback.beats.awaitValue { true }

        assertEquals(true, event.isStrong)
    }

    @Test
    fun `given feedback disabled when metronome plays then no beats are emitted`() = runTest {
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Metronome, PlayProgress(490.milliseconds))

        val event = withTimeoutOrNull(1.seconds) { feedback.beats.first() }

        assertNull(event)
    }

    @Test
    fun `given vibration enabled when sound test plays then no beats are emitted`() = runTest {
        preferences.vibrateOnBeat.value = true
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.Calibration, PlayProgress(490.milliseconds))

        val event = withTimeoutOrNull(1.seconds) { feedback.beats.first() }

        assertNull(event)
    }
}
