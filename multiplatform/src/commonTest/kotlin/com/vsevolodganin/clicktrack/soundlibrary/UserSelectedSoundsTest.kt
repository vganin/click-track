package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundSource
import com.vsevolodganin.clicktrack.model.ClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.storage.ClickSoundsRepository
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestDatabase
import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class UserSelectedSoundsTest : PlatformTest() {
    private val preferences = TestUserPreferences().repository
    private val clickSoundsRepository = ClickSoundsRepository(createTestDatabase(), Json)
    private val userSounds = ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak"))

    @Test
    fun `given nothing selected when getting sounds then default builtin sounds are provided`() = runTest {
        val userSelectedSounds = UserSelectedSounds(preferences, clickSoundsRepository)

        val selected = userSelectedSounds.get()

        selected.awaitValue { it == BuiltinClickSounds.BEEP.sounds }
    }

    @Test
    fun `given stored user sounds when selecting them then they are provided`() = runTest {
        clickSoundsRepository.insert(userSounds)
        val selected = UserSelectedSounds(preferences, clickSoundsRepository).get()

        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)

        selected.awaitValue { it == userSounds }
    }

    @Test
    fun `given selected user sounds when removing them then null is provided`() = runTest {
        clickSoundsRepository.insert(userSounds)
        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)
        val selected = UserSelectedSounds(preferences, clickSoundsRepository).get()
        selected.awaitValue { it == userSounds }

        clickSoundsRepository.remove(listOf(ClickSoundsId.Database(1)))

        selected.awaitValue { it == null }
    }

    @Test
    fun `given selected user sounds when selecting builtin sounds then builtin sounds are provided`() = runTest {
        clickSoundsRepository.insert(userSounds)
        preferences.selectedSoundsId.value = ClickSoundsId.Database(1)
        val selected = UserSelectedSounds(preferences, clickSoundsRepository).get()

        preferences.selectedSoundsId.value = ClickSoundsId.Builtin(BuiltinClickSounds.COWBELL)

        selected.awaitValue { it == BuiltinClickSounds.COWBELL.sounds }
    }
}
