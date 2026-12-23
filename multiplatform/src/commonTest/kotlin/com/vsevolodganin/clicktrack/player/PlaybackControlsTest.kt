package com.vsevolodganin.clicktrack.player

import kotlin.test.Test
import kotlin.test.assertEquals

class PlaybackControlsTest {
    @Test
    fun `given both without system controls when resolving then the notification is used`() {
        val available = listOf(PlaybackControls.NOTIFICATION, PlaybackControls.PLAYER)

        val controls = PlaybackControls.BOTH.orAvailable(available)

        assertEquals(PlaybackControls.NOTIFICATION, controls)
    }

    @Test
    fun `given available choice when resolving then it is kept`() {
        val available = PlaybackControls.entries

        val controls = PlaybackControls.BOTH.orAvailable(available)

        assertEquals(PlaybackControls.BOTH, controls)
    }
}
