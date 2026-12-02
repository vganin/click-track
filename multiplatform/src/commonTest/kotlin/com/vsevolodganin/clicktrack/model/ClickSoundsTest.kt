package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

class ClickSoundsTest {
    private val strong = ClickSoundSource("strong")
    private val weak = ClickSoundSource("weak")

    @Test
    fun `given sounds when getting beat by type then matching source is returned`() {
        val sounds = ClickSounds(strongBeat = strong, weakBeat = weak)

        val beats = listOf(sounds.beatByType(ClickSoundType.STRONG), sounds.beatByType(ClickSoundType.WEAK))

        assertEquals(listOf(strong, weak), beats)
    }

    @Test
    fun `given sounds with missing sources when iterating then missing sources are skipped`() {
        val sounds = listOf(ClickSounds(strong, weak), ClickSounds(null, weak), ClickSounds(null, null))

        val iterated = sounds.map { it.asIterable.toList() }

        assertEquals(listOf(listOf(strong, weak), listOf(weak), emptyList()), iterated)
    }

    @Test
    fun `given legacy value key when deserializing sound source then uri is read`() {
        val json = """{"value":"uri"}"""

        val source = Json.decodeFromString<ClickSoundSource>(json)

        assertEquals(ClickSoundSource("uri"), source)
    }

    @Test
    fun `given uri key when deserializing sound source then uri is read`() {
        val json = """{"uri":"uri"}"""

        val source = Json.decodeFromString<ClickSoundSource>(json)

        assertEquals(ClickSoundSource("uri"), source)
    }

    @Test
    fun `given database sounds id when serializing and deserializing then it is preserved`() {
        val id: ClickSoundsId = ClickSoundsId.Database(5)

        val decoded = Json.decodeFromString<ClickSoundsId>(Json.encodeToString(id))

        assertEquals(id, decoded)
    }
}
