package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class IosOtherAudioTest {
    private val preferences = TestUserPreferences().repository

    @Test
    fun `given enabled setting when reading it for each choice then only the player turns it off`() {
        preferences.ignoreAudioFocus.value = true

        val effective = PlaybackControls.entries.associateWith { controls ->
            preferences.playbackControls.value = controls
            preferences.playsWithOtherAudio
        }

        assertEquals(
            mapOf(PlaybackControls.NOTIFICATION to true, PlaybackControls.PLAYER to false, PlaybackControls.BOTH to true),
            effective,
        )
    }

    @Test
    fun `given enabled setting and no choice of controls when reading it then it counts as off`() {
        preferences.ignoreAudioFocus.value = true

        val playsWithOtherAudio = preferences.playsWithOtherAudio

        assertFalse(playsWithOtherAudio)
    }

    @Test
    fun `given disabled setting when the live activity is chosen then it stays off`() {
        preferences.ignoreAudioFocus.value = false

        preferences.playbackControls.value = PlaybackControls.NOTIFICATION

        assertFalse(preferences.playsWithOtherAudio)
    }

    @Test
    fun `given enabled setting when switching to the player and back then the saved value applies again`() = runTest {
        preferences.ignoreAudioFocus.value = true
        preferences.playbackControls.value = PlaybackControls.PLAYER
        preferences.playsWithOtherAudioFlow.awaitValue { !it }

        preferences.playbackControls.value = PlaybackControls.BOTH

        preferences.playsWithOtherAudioFlow.awaitValue { it }
        assertTrue(preferences.ignoreAudioFocus.value)
    }

    @Test
    fun `given any iPhone when listing controls then one that allows other audio can be chosen`() {
        val available = availablePlaybackControls

        val canUnlock = available.any { it.canPlayWithOtherAudio }

        assertTrue(canUnlock)
    }
}
