package com.vsevolodganin.clicktrack.storage

import app.cash.turbine.test
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.UserClickSounds
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class ClickSoundsRepositoryTest {
    private val repository = ClickSoundsRepository(createTestDatabase(), Json)

    private val id = ClickSoundsId.Database(1)
    private val sounds = ClickSounds(strongBeat = ClickSoundSource("strong"), weakBeat = null)
    private val otherSounds = ClickSounds(strongBeat = null, weakBeat = ClickSoundSource("weak"))

    @Test
    fun `given empty repository when inserting sounds then all are returned`() = runTest {
        val inserted = listOf(sounds, otherSounds)

        inserted.forEach(repository::insert)

        assertEquals(
            listOf(UserClickSounds(ClickSoundsId.Database(1), sounds), UserClickSounds(ClickSoundsId.Database(2), otherSounds)),
            repository.getAll().first(),
        )
    }

    @Test
    fun `given observed sounds when updating by id then new value is emitted`() = runTest {
        repository.insert(sounds)
        repository.getById(id).test {
            skipItems(1)

            repository.update(id, otherSounds)

            assertEquals(UserClickSounds(id, otherSounds), awaitItem())
        }
    }

    @Test
    fun `given observed sounds when updating with user sounds then new value is emitted`() = runTest {
        repository.insert(sounds)
        repository.getById(id).test {
            skipItems(1)

            repository.update(UserClickSounds(id, otherSounds))

            assertEquals(UserClickSounds(id, otherSounds), awaitItem())
        }
    }

    @Test
    fun `given observed sounds when removing them then null is emitted`() = runTest {
        repository.insert(sounds)
        repository.getById(id).test {
            skipItems(1)

            repository.remove(id)

            assertNull(awaitItem())
        }
    }

    @Test
    fun `given stored sounds when updating weak beat then only weak beat changes`() = runTest {
        repository.insert(sounds)

        repository.updateFile(id, ClickSoundType.WEAK, "weak")

        assertEquals(ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak")), repository.getById(id).first()?.value)
    }

    @Test
    fun `given stored sounds when updating strong beat then only strong beat changes`() = runTest {
        repository.insert(otherSounds)

        repository.updateFile(id, ClickSoundType.STRONG, "strong")

        assertEquals(ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak")), repository.getById(id).first()?.value)
    }

    @Test
    fun `given missing sounds when updating beat then nothing is stored`() = runTest {
        val missingId = ClickSoundsId.Database(5)

        repository.updateFile(missingId, ClickSoundType.WEAK, "weak")

        assertEquals(emptyList(), repository.getAll().first())
    }

    @Test
    fun `given sounds when inserting them then generated id is returned`() = runTest {
        repository.insert(sounds)

        val secondId = repository.insert(otherSounds)

        assertEquals(otherSounds, repository.getById(secondId).first()?.value)
    }

    @Test
    fun `given beat with volume and pitch when replacing its file then settings are kept`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("strong", volume = 0.5f, pitch = 3), null))

        repository.updateFile(id, ClickSoundType.STRONG, "replaced")

        assertEquals(ClickSoundSource("replaced", volume = 0.5f, pitch = 3), repository.getById(id).first()?.value?.strongBeat)
    }

    @Test
    fun `given weak beat reusing strong file when replacing strong file then weak beat follows`() = runTest {
        repository.insert(ClickSounds(ClickSoundSource("strong"), ClickSoundSource("strong", volume = 0.6f)))

        repository.updateFile(id, ClickSoundType.STRONG, "replaced")

        assertEquals(
            ClickSounds(ClickSoundSource("replaced"), ClickSoundSource("replaced", volume = 0.6f)),
            repository.getById(id).first()?.value,
        )
    }

    @Test
    fun `given removed sounds when restoring them then they come back under the same id`() = runTest {
        repository.insert(sounds)
        val stored = repository.getById(id).first()!!
        repository.remove(id)

        repository.restore(stored)

        assertEquals(stored, repository.getById(id).first())
    }

    @Test
    fun `given stored sounds when transforming them then transformed value is stored`() = runTest {
        repository.insert(sounds)

        repository.update(id) { it.copy(name = "Kit") }

        assertEquals("Kit", repository.getById(id).first()?.value?.name)
    }
}
