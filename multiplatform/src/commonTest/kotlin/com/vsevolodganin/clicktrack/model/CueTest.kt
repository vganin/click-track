package com.vsevolodganin.clicktrack.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json

class CueTest {
    @Test
    fun `given negative beats when creating duration then it fails`() {
        val value = -1

        assertFailsWith<IllegalArgumentException> { CueDuration.Beats(value) }
    }

    @Test
    fun `given negative measures when creating duration then it fails`() {
        val value = -1

        assertFailsWith<IllegalArgumentException> { CueDuration.Measures(value) }
    }

    @Test
    fun `given negative time when creating duration then it fails`() {
        val value = (-1).seconds

        assertFailsWith<IllegalArgumentException> { CueDuration.Time(value) }
    }

    @Test
    fun `given each duration kind when reading type then matching type is returned`() {
        val durations = listOf(CueDuration.Beats(1), CueDuration.Measures(1), CueDuration.Time(1.seconds))

        val types = durations.map { it.type }

        assertEquals(listOf(CueDuration.Type.BEATS, CueDuration.Type.MEASURES, CueDuration.Type.TIME), types)
    }

    @Test
    fun `given time duration when converting to time then tempo is ignored`() {
        val duration = CueDuration.Time(3.seconds)

        val time = duration.asTimeGiven(60.bpm, TimeSignature(3, 4))

        assertEquals(3.seconds, time)
    }

    @Test
    fun `given beats duration when converting to time then tempo is applied`() {
        val duration = CueDuration.Beats(4)

        val time = duration.asTimeGiven(120.bpm, TimeSignature(3, 4))

        assertEquals(2.seconds, time)
    }

    @Test
    fun `given measures duration when converting to time then tempo and time signature are applied`() {
        val duration = CueDuration.Measures(2)

        val time = duration.asTimeGiven(120.bpm, TimeSignature(3, 4))

        assertEquals(3.seconds, time)
    }

    @Test
    fun `given negative note count when creating time signature then it fails`() {
        val noteCount = -1

        assertFailsWith<IllegalArgumentException> { TimeSignature(noteCount, 4) }
    }

    @Test
    fun `given negative note value when creating time signature then it fails`() {
        val noteValue = -1

        assertFailsWith<IllegalArgumentException> { TimeSignature(4, noteValue) }
    }

    @Test
    fun `given cue when computing duration with offset then offset tempo is used`() {
        val cue = Cue(bpm = 100.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Beats(2))

        val durations =
            listOf(cue.durationAsTimeWithBpmOffset(BeatsPerMinuteOffset(20)), cue.durationAsTimeWithBpmOffset(BeatsPerMinuteOffset.ZERO))

        assertEquals(listOf(1.seconds, 1200.milliseconds), durations)
    }

    @Test
    fun `given defaults when reading them then default cue is one measure of 4 4 at 120 bpm`() {
        val cue = DefaultCue

        val values = listOf(cue.name, cue.bpm, cue.timeSignature, cue.duration, cue.pattern)

        assertEquals(
            listOf(
                null,
                120.bpm,
                TimeSignature(4, 4),
                CueDuration.Measures(1),
                NotePattern.STRAIGHT_X1,
            ),
            values,
        )
    }

    @Test
    fun `given click track with offset when computing duration then cue durations are summed with offset`() {
        val clickTrack = ClickTrack(
            name = "Track",
            cues = listOf(
                Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(1)),
                Cue(bpm = 60.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(10.seconds)),
            ),
            loop = false,
            tempoOffset = BeatsPerMinuteOffset(60),
        )

        val duration = clickTrack.durationInTime

        assertEquals(12.seconds, duration)
    }

    @Test
    fun `given click track without cues when computing duration then it is zero`() {
        val clickTrack = ClickTrack(name = "", cues = emptyList(), loop = true)

        val duration = clickTrack.durationInTime

        assertEquals(Duration.ZERO, duration)
    }

    @Test
    fun `given click track stored with the old names when deserializing then it is read`() {
        val stored = """{"name":"Track","cues":[""" +
            """{"name":"A","bpm":{"value":90},"timeSignature":{"noteCount":3,"noteDuration":8},""" +
            """"duration":{"type":"com.vsevolodganin.clicktrack.lib.CueDuration.Time","value":1.25E10},"pattern":"TRIPLET_X2"},""" +
            """{"bpm":{"value":90},"timeSignature":{"noteCount":3,"noteDuration":4},""" +
            """"duration":{"type":"com.vsevolodganin.clicktrack.lib.CueDuration.Beats","value":0}},""" +
            """{"name":null,"bpm":{"value":90},"timeSignature":{"noteCount":3,"noteDuration":4},""" +
            """"duration":{"type":"com.vsevolodganin.clicktrack.lib.CueDuration.Measures","value":2}}""" +
            """],"loop":true,"tempoDiff":{"value":5}}"""

        val decoded = Json.decodeFromString<ClickTrack>(stored)

        val expected = ClickTrack(
            name = "Track",
            cues = listOf(
                Cue("A", 90.bpm, TimeSignature(3, 8), CueDuration.Time(12500.milliseconds), NotePattern.TRIPLET_X2),
                Cue(null, 90.bpm, TimeSignature(3, 4), CueDuration.Beats(0)),
                Cue(null, 90.bpm, TimeSignature(3, 4), CueDuration.Measures(2)),
            ),
            loop = true,
            tempoOffset = BeatsPerMinuteOffset(5),
        )
        assertEquals(expected, decoded)
    }

    @Test
    fun `given serialized click track when deserializing then original is restored`() {
        val clickTrack = ClickTrack(
            name = "Track",
            cues = listOf(Cue(name = "A", bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(2.seconds))),
            loop = true,
            tempoOffset = BeatsPerMinuteOffset(5),
        )
        val encoded = Json.encodeToString(clickTrack)

        val decoded = Json.decodeFromString<ClickTrack>(encoded)

        assertEquals(clickTrack, decoded)
    }

    @Test
    fun `given each duration kind when serializing and deserializing then it is preserved`() {
        val durations = listOf(CueDuration.Beats(3), CueDuration.Measures(2), CueDuration.Time(1500.milliseconds))

        val decoded = durations.map { Json.decodeFromString<CueDuration>(Json.encodeToString<CueDuration>(it)) }

        assertEquals(durations, decoded)
    }
}
