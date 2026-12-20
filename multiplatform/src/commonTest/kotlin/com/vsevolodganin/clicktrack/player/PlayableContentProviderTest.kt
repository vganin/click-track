package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.soundlibrary.soundTestClickTrack
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.testutil.TestStringResolver
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class PlayableContentProviderTest {
    private val preferences = TestUserPreferences().repository
    private val clickTrackRepository = ClickTrackRepository(createTestDatabase(), Json)
    private val provider = PlayableContentProvider(clickTrackRepository, preferences, TestStringResolver())

    @Test
    fun `given stored click track when getting its flow then stored click track is emitted`() = runTest {
        val clickTrack = ClickTrack("Track", listOf(DefaultCue), loop = false)
        val id = clickTrackRepository.insert(clickTrack)

        val emitted = provider.clickTrackFlow(id).first()

        assertEquals(clickTrack, emitted)
    }

    @Test
    fun `given missing click track when getting its flow then null is emitted`() = runTest {
        val id = ClickTrackId.Database(100)

        val emitted = provider.clickTrackFlow(id).first()

        assertNull(emitted)
    }

    @Test
    fun `given sounds test id when getting its flow then looped bar at metronome tempo is emitted`() = runTest {
        preferences.metronomeBpm.value = 90.bpm
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(1))

        val emitted = provider.clickTrackFlow(id).awaitValue { it?.cues?.single()?.bpm == 90.bpm }

        assertEquals(soundTestClickTrack(90.bpm, TimeSignature(3, 4), loop = true), emitted)
    }

    @Test
    fun `given single bar sounds test id when getting its flow then one bar without loop is emitted`() = runTest {
        val id = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(1), loop = false)

        val emitted = assertNotNull(provider.clickTrackFlow(id).first())

        assertEquals(false, emitted.loop)
        assertEquals(CueDuration.Beats(4), emitted.cues.single().duration)
    }

    @Test
    fun `given default preferences when getting metronome flow then looped measure at default tempo is emitted`() = runTest {
        val id = ClickTrackId.Builtin.Metronome

        val emitted = assertNotNull(provider.clickTrackFlow(id).first())

        assertEquals(true, emitted.loop)
        assertEquals(120.bpm, emitted.cues.single().bpm)
    }

    @Test
    fun `given observed metronome when preferences change then updated metronome is emitted`() = runTest {
        val flow = provider.clickTrackFlow(ClickTrackId.Builtin.Metronome)

        preferences.metronomeBpm.value = 80.bpm
        preferences.metronomePattern.value = NotePattern.TRIPLET_X2
        preferences.metronomeTimeSignature.value = TimeSignature(3, 4)

        val updated = assertNotNull(flow.awaitValue { it?.cues?.single()?.timeSignature == TimeSignature(3, 4) })
        assertEquals(80.bpm, updated.cues.single().bpm)
        assertEquals(NotePattern.TRIPLET_X2, updated.cues.single().pattern)
        assertEquals(CueDuration.Beats(3), updated.cues.single().duration)
    }

    @Test
    fun `given stored polyrhythm when getting polyrhythm flow then it is emitted`() = runTest {
        preferences.polyrhythm.value = TwoLayerPolyrhythm(90.bpm, 4, 3)

        val emitted = provider.twoLayerPolyrhythmFlow().first()

        assertEquals(TwoLayerPolyrhythm(90.bpm, 4, 3), emitted)
    }
}
