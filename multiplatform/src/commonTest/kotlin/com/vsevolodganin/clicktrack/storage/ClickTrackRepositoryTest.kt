package com.vsevolodganin.clicktrack.storage

import app.cash.turbine.test
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithSpecificId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.premade.PreMadeClickTracks
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickTrackRepositoryTest {
    private val database = createTestDatabase()
    private val repository = ClickTrackRepository(database, Json)

    private val first = ClickTrack(name = "First", cues = listOf(DefaultCue), loop = false)
    private val second = ClickTrack(name = "Second", cues = listOf(DefaultCue, DefaultCue), loop = true)

    @Test
    fun `given empty repository when inserting click tracks then they are returned in insertion order`() = runTest {
        val clickTracks = listOf(first, second)

        val ids = clickTracks.map(repository::insert)

        assertEquals(ids.zip(clickTracks).map { (id, clickTrack) -> ClickTrackWithSpecificId(id, clickTrack) }, repository.getAll().first())
    }

    @Test
    fun `given click track stored with the old names when saving it again then it stays the same`() = runTest {
        val stored = """{"name":"Old","cues":[{"bpm":{"value":120},"timeSignature":{"noteCount":4,"noteDuration":4},""" +
            """"duration":{"type":"com.vsevolodganin.clicktrack.lib.CueDuration.Measures","value":1}}],"loop":true,"tempoDiff":{"value":5}}"""
        database.sqlClickTrackQueries.insert(name = "Old", serializedValue = stored, ordinal = 0)
        val read = repository.getAll().first().single()

        repository.update(read.id, read.value)

        assertEquals(ClickTrack("Old", listOf(DefaultCue), loop = true, tempoOffset = BeatsPerMinuteOffset(5)), read.value)
        assertEquals(listOf(read), repository.getAll().first())
    }

    @Test
    fun `given stored click tracks when getting names then all names are returned`() {
        repository.insert(first)
        repository.insert(second)

        val names = repository.getAllNames()

        assertEquals(listOf("First", "Second"), names)
    }

    @Test
    fun `given stored click track when getting by id then it is emitted`() = runTest {
        val id = repository.insert(first)

        val clickTrack = repository.getById(id).first()

        assertEquals(ClickTrackWithSpecificId(id, first), clickTrack)
    }

    @Test
    fun `given observed click track when updating it then new value is emitted`() = runTest {
        val id = repository.insert(first)
        repository.getById(id).test {
            skipItems(1)

            repository.update(id, second)

            assertEquals(ClickTrackWithSpecificId(id, second), awaitItem())
        }
    }

    @Test
    fun `given observed click track when removing it then null is emitted`() = runTest {
        val id = repository.insert(first)
        repository.getById(id).test {
            skipItems(1)

            repository.remove(listOf(id))

            assertNull(awaitItem())
        }
    }

    @Test
    fun `given empty repository when getting missing id then null is emitted`() = runTest {
        val id = ClickTrackId.Database(42)

        val clickTrack = repository.getById(id).first()

        assertNull(clickTrack)
    }

    @Test
    fun `given stored click tracks when updating ordering then they are returned in new order`() = runTest {
        val firstId = repository.insert(first)
        val secondId = repository.insert(second)

        repository.updateOrdering(listOf(secondId, firstId))

        assertEquals(listOf(secondId, firstId), repository.getAll().first().map { it.id })
    }

    @Test
    fun `given stored click tracks when duplicating the first one then its copy is put right after it`() = runTest {
        val firstId = repository.insert(first)
        val secondId = repository.insert(second)

        val copyId = repository.duplicate(firstId, name = "Copy")!!

        val expected = listOf(firstId to first, copyId to first.copy(name = "Copy"), secondId to second)
        assertEquals(expected.map { (id, clickTrack) -> ClickTrackWithSpecificId(id, clickTrack) }, repository.getAll().first())
    }

    @Test
    fun `given click track with repeated cues and a vamp when duplicating it then its copy keeps them`() = runTest {
        val clickTrack = second.copy(
            cues = listOf(DefaultCue, DefaultCue.copy(isVamp = true)),
            tempoOffset = BeatsPerMinuteOffset(5),
            section = CueSection(first = 0, last = 1),
        )
        val id = repository.insert(clickTrack)

        val copyId = repository.duplicate(id, name = "Copy")!!

        assertEquals(clickTrack.copy(name = "Copy"), repository.getById(copyId).first()?.value)
    }

    @Test
    fun `given missing click track when duplicating it then nothing is stored`() = runTest {
        val copyId = repository.duplicate(ClickTrackId.Database(42), name = "Copy")

        assertNull(copyId)
        assertEquals(emptyList(), repository.getAll().first())
    }

    @Test
    fun `given fresh install when migrating then premade click tracks are inserted`() = runTest {
        val fromVersion = UserPreferencesRepository.Const.NO_APP_VERSION_CODE

        repository.migrate(fromVersion, 10)

        assertEquals(PreMadeClickTracks.DATA, repository.getAll().first().map { it.value })
    }

    @Test
    fun `given existing install when migrating then nothing is inserted`() = runTest {
        val fromVersion = 5

        repository.migrate(fromVersion, 10)

        assertEquals(emptyList(), repository.getAll().first())
    }

    @Test
    fun `given removed click track whose id is taken when restoring it then both click tracks are kept`() = runTest {
        val removed = repository.remove(listOf(repository.insert(first)))
        repository.insert(second)

        repository.restore(removed)

        assertEquals(setOf(first, second), repository.getAll().first().map { it.value }.toSet())
    }
}
