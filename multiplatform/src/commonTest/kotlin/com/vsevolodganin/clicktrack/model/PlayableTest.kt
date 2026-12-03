package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json

class PlayableTest {
    @Test
    fun `given paused progress emitted earlier when reading real position then stored position is returned`() {
        val progress = PlayProgress(
            position = 3.seconds,
            isPaused = true,
            emissionTime =
                PlayableProgressTimeSource.markNow() + (-10).seconds,
        )

        val position = progress.realPosition

        assertEquals(3.seconds, position)
    }

    @Test
    fun `given running progress emitted earlier when reading real position then elapsed time is added`() {
        val progress = PlayProgress(position = 3.seconds, emissionTime = PlayableProgressTimeSource.markNow() + (-10).seconds)

        val position = progress.realPosition

        assertTrue(position >= 13.seconds)
    }

    @Test
    fun `given time mark when shifting back then elapsed time grows`() {
        val mark = PlayableProgressTimeSource.markNow()

        val shifted = mark - 5.seconds

        assertTrue(shifted.elapsedNow() >= 5.seconds)
    }

    @Test
    fun `given time mark when shifting forward then elapsed time is negative`() {
        val mark = PlayableProgressTimeSource.markNow()

        val shifted = mark + 5.seconds

        assertTrue(shifted.elapsedNow() < 0.seconds)
    }

    @Test
    fun `given progress when serializing and deserializing then it is preserved`() {
        val progress = PlayProgress(position = 2.seconds, isPaused = true)

        val decoded = Json.decodeFromString<PlayProgress>(Json.encodeToString(progress))

        assertEquals(progress, decoded)
    }

    @Test
    fun `given polyrhythm when computing duration then it spans first layer beats`() {
        val polyrhythm = TwoLayerPolyrhythm(60.bpm, 3, 2)

        val duration = polyrhythm.durationInTime

        assertEquals(3.seconds, duration)
    }

    @Test
    fun `given polyrhythms with and without empty layers when checking playability then only non empty ones are playable`() {
        val polyrhythms = listOf(TwoLayerPolyrhythm(60.bpm, 3, 2), TwoLayerPolyrhythm(60.bpm, 0, 2), TwoLayerPolyrhythm(60.bpm, 3, 0))

        val playable = polyrhythms.map { it.isPlayable() }

        assertEquals(listOf(true, false, false), playable)
    }

    @Test
    fun `given playable ids when serializing and deserializing then they are preserved`() {
        val ids = listOf<PlayableId>(ClickTrackId.Database(3), ClickTrackId.Builtin.Metronome, TwoLayerPolyrhythmId)

        val decoded = ids.map { Json.decodeFromString<PlayableId>(Json.encodeToString(it)) }

        assertEquals(ids, decoded)
    }

    @Test
    fun `given sounds test id when serializing and deserializing then sounds id is preserved`() {
        val id: PlayableId = ClickTrackId.Builtin.ClickSoundsTest(ClickSoundsId.Database(7))

        val decoded = Json.decodeFromString<PlayableId>(Json.encodeToString(id))

        assertEquals(ClickSoundsId.Database(7), assertIs<ClickTrackId.Builtin.ClickSoundsTest>(decoded).soundsId)
    }

    @Test
    fun `given click track with id when serializing and deserializing then it is preserved`() {
        val value = ClickTrackWithSpecificId(ClickTrackId.Database(1), ClickTrack("Name", listOf(DefaultCue), loop = false))

        val decoded = Json.decodeFromString<ClickTrackWithDatabaseId>(Json.encodeToString(value))

        assertEquals(value, decoded)
    }

    @Test
    fun `given id and sounds when creating user click sounds then both are kept`() {
        val sounds = ClickSounds(ClickSoundSource("strong"), ClickSoundSource("weak"))

        val userSounds = UserClickSounds(ClickSoundsId.Database(1), sounds)

        assertEquals(ClickSoundsId.Database(1) to sounds, userSounds.id to userSounds.value)
    }
}
