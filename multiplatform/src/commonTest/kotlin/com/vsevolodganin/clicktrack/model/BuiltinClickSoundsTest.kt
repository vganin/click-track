package com.vsevolodganin.clicktrack.model

import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltinClickSoundsTest : PlatformTest() {
    @Test
    fun `given builtin sounds when reading storage keys then they are unique`() {
        val sounds = BuiltinClickSounds.entries

        val keys = sounds.map { it.storageKey }.toSet()

        assertEquals(sounds.size, keys.size)
    }

    @Test
    fun `given builtin sounds when reading sources then both beats point to wav files`() {
        val sounds = BuiltinClickSounds.entries

        val uris = sounds.flatMap { listOf(it.sounds.strongBeat?.uri, it.sounds.weakBeat?.uri) }

        assertTrue(uris.all { it != null && it.endsWith(".wav") })
    }

    @Test
    fun `given builtin sounds id when serializing and deserializing then it is preserved`() {
        val id: ClickSoundsId = ClickSoundsId.Builtin(BuiltinClickSounds.COWBELL)

        val decoded = Json.decodeFromString<ClickSoundsId>(Json.encodeToString(id))

        assertEquals(id, decoded)
    }
}
