package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidPlaybackControlsTest {
    @Test
    fun `given empty settings when reading playback controls then the notification is used`() {
        val preferences = TestUserPreferences()

        val controls = preferences.repository.playbackControls.value

        assertEquals(PlaybackControls.NOTIFICATION, controls)
    }

    @Test
    fun `given enabled other audio when the player is chosen then it stays on`() {
        val preferences = TestUserPreferences().repository
        preferences.ignoreAudioFocus.value = true

        preferences.playbackControls.value = PlaybackControls.PLAYER

        assertEquals(true, preferences.playsWithOtherAudio)
    }

    @Test
    fun `given available playback controls when listing them then the default is first`() {
        val available = availablePlaybackControls

        val first = available.first()

        assertEquals(defaultPlaybackControls, first)
    }
}
