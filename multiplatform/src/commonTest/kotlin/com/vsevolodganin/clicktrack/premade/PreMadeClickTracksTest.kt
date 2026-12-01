package com.vsevolodganin.clicktrack.premade

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration

class PreMadeClickTracksTest {
    @Test
    fun `given premade click tracks when reading names then they are distinct`() {
        val data = PreMadeClickTracks.DATA

        val names = data.map { it.name }.toSet()

        assertEquals(3, names.size)
    }

    @Test
    fun `given premade click tracks when computing durations then all are playable`() {
        val data = PreMadeClickTracks.DATA

        val durations = data.map { it.durationInTime }

        assertTrue(durations.all { it > Duration.ZERO })
        assertTrue(data.all { it.cues.isNotEmpty() })
    }
}
