package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythmId
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChangeTempoTest {
    private val preferences = TestUserPreferences().repository

    @Test
    fun `given metronome when changing tempo then metronome tempo changes`() = runTest {
        val bpm = preferences.metronomeBpm.value

        preferences.changeTempo(ClickTrackId.Builtin.Metronome, difference = 5)

        val expected = (bpm.value + 5).bpm
        assertEquals(expected, preferences.metronomeBpm.flow.awaitValue { it == expected })
    }

    @Test
    fun `given polyrhythm when changing tempo then polyrhythm tempo changes`() = runTest {
        val bpm = preferences.polyrhythm.value.bpm

        preferences.changeTempo(TwoLayerPolyrhythmId, difference = -5)

        val expected = (bpm.value - 5).bpm
        assertEquals(expected, preferences.polyrhythm.flow.awaitValue { it.bpm == expected }.bpm)
    }
}
