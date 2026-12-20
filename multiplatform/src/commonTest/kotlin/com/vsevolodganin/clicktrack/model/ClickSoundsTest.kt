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

    @Test
    fun `given sounds stored before names and volumes when deserializing then defaults are used`() {
        val json = """{"strongBeat":{"uri":"strong"},"weakBeat":null}"""

        val sounds = Json.decodeFromString<ClickSounds>(json)

        assertEquals(ClickSounds(ClickSoundSource("strong", volume = 1f, pitch = 0), null, name = null), sounds)
    }

    @Test
    fun `given weak beat with strong beat file when checking reuse then it is reported`() {
        val sounds = ClickSounds(strong, strong.copy(volume = 0.6f))

        val isSame = sounds.isWeakBeatSameAsStrong

        assertEquals(true, isSame)
    }

    @Test
    fun `given missing strong beat when checking reuse then it is not reported`() {
        val sounds = ClickSounds(null, null)

        val isSame = sounds.isWeakBeatSameAsStrong

        assertEquals(false, isSame)
    }

    @Test
    fun `given sounds when replacing beat by type then only that beat changes`() {
        val sounds = ClickSounds(strong, weak, name = "Kit")

        val replaced = sounds.withBeat(ClickSoundType.WEAK, null)

        assertEquals(ClickSounds(strong, null, name = "Kit"), replaced)
    }
}
