package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.DefaultCue
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.premade.PreMadeClickTracks
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class ClickTrackFileFormatTest {
    private val format = ClickTrackFileFormat()

    private val clickTrack = ClickTrack(
        name = "Песня \"1\"",
        cues = listOf(
            Cue("Intro", 90.bpm, TimeSignature(7, 8), CueDuration.Measures(4), NotePattern.TRIPLET_X2, endBpm = 140.bpm),
            Cue(null, 120.bpm, TimeSignature(4, 4), CueDuration.Beats(3), accents = listOf(BeatAccent.WEAK, BeatAccent.MUTED)),
            Cue("End", 999.bpm, TimeSignature(3, 4), CueDuration.Time(12345.milliseconds)),
        ),
        loop = true,
        tempoOffset = BeatsPerMinuteOffset(-5),
        section = CueSection(1, 2),
    )

    private fun file(cue: String = CUE) = """{"clickTracks":[{"name":"Song","cues":[$cue],"loop":false}]}"""

    @Test
    fun `given click tracks when encoding and decoding then they are the same`() {
        val clickTracks = PreMadeClickTracks.DATA + clickTrack

        val decoded = format.decode(format.encode(clickTracks))

        assertEquals(ClickTrackFileContent.ClickTracks(clickTracks), decoded)
    }

    @Test
    fun `given click track when encoding then the file has the documented shape without defaults`() {
        val clickTrack = ClickTrack("Song", listOf(DefaultCue.copy(name = "Intro")), loop = true)

        val text = format.encode(listOf(clickTrack))

        assertEquals(
            """
            {
              "clickTracks": [
                {
                  "name": "Song",
                  "cues": [
                    {
                      "name": "Intro",
                      "bpm": {
                        "value": 120
                      },
                      "timeSignature": {
                        "noteCount": 4,
                        "noteValue": 4
                      },
                      "duration": {
                        "type": "measures",
                        "value": 1
                      }
                    }
                  ],
                  "loop": true
                }
              ]
            }
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `given minimal file when decoding then defaults are used`() {
        val text = file()

        val decoded = format.decode(text)

        assertEquals(ClickTrackFileContent.ClickTracks(listOf(ClickTrack("Song", listOf(DefaultCue), loop = false))), decoded)
    }

    @Test
    fun `given damaged json when decoding then the error has a short explanation`() {
        val texts = listOf("", "not json", file().dropLast(3))

        val errors = texts.map(format::decode)

        errors.forEach {
            val details = assertIs<ClickTrackFileError.NotJson>(it).details
            assertTrue(details.isNotBlank() && "\n" !in details, details)
        }
    }

    @Test
    fun `given foreign json when decoding then there are no click tracks`() {
        val texts = listOf("[]", "{}", "1", """{"clickTracks":[]}""", """{"name":"package"}""")

        val errors = texts.map(format::decode)

        assertEquals(texts.map { ClickTrackFileError.NoClickTracks }, errors)
    }

    @Test
    fun `given file with something new when decoding then it is not supported`() {
        val texts = mapOf(
            """{"clickTracks":[],"new":1}""" to "'new'",
            file().replace("\"loop\"", "\"new\":1,\"loop\"") to "'new'",
            file("$CUE,${CUE.replace("{\"bpm\"", "{\"new\":1,\"bpm\"")}") to "cues[1]",
            file(CUE.replace("measures", "until_tapped")) to "until_tapped",
            file(CUE.replace("{\"bpm\"", "{\"pattern\":\"NEW\",\"bpm\"")) to "NEW",
            file(CUE.replace("{\"bpm\"", "{\"accents\":[\"NEW\"],\"bpm\"")) to "NEW",
        )

        val errors = texts.keys.associateWith(format::decode)

        errors.forEach { (text, error) ->
            val details = assertIs<ClickTrackFileError.NotSupported>(error, text).details
            assertContains(details, texts.getValue(text))
            assertFalse("\n" in details, details)
        }
    }

    @Test
    fun `given file with a mistake when decoding then the click track is named and the mistake is explained`() {
        val cues = mapOf(
            CUE.replace("120", "1000") to "1000",
            CUE.replace("120", "\"fast\"") to "bpm.value",
            CUE.replace("\"noteCount\":4", "\"noteCount\":100") to "100/4",
            CUE.replace("\"noteValue\":4", "\"noteValue\":0") to "4/0",
            CUE.replace("\"value\":1}", "\"value\":-1}") to "-1",
            CUE.replace("\"value\":1}", "\"value\":0}") to "0s",
            CUE.replace("\"value\":1}", "\"value\":2000000000}") to "100 hours",
            CUE.replace("\"measures\",\"value\":1}", "\"time\",\"value\":12}") to "12ns",
            CUE.replace("\"measures\",\"value\":1}", "\"time\",\"value\":1e300}") to "Infinity",
            "" to "0s",
            "{}" to "bpm",
        )

        val errors = cues.keys.associateWith {
            format.decode("""{"clickTracks":[{"name":"Right","cues":[$CUE],"loop":false},{"name":"Wrong","cues":[$it],"loop":false}]}""")
        }

        errors.forEach { (cue, error) ->
            val mistake = assertIs<ClickTrackFileError.Mistake>(error, cue)
            assertEquals("Wrong", mistake.clickTrackName)
            assertContains(mistake.details, cues.getValue(cue))
            assertFalse("\n" in mistake.details, mistake.details)
        }
    }

    @Test
    fun `given one beat at the highest tempo when decoding then it is opened`() {
        val shortest = ClickTrack("Song", listOf(DefaultCue.copy(bpm = 999.bpm, duration = CueDuration.Beats(1))), loop = true)

        val decoded = format.decode(format.encode(listOf(shortest)))

        assertEquals(ClickTrackFileContent.ClickTracks(listOf(shortest)), decoded)
    }

    @Test
    fun `given gradual tempo change when decoding then the length follows the changing tempo`() {
        val cue = DefaultCue.copy(bpm = 1.bpm, endBpm = 999.bpm, duration = CueDuration.Beats(8000))
        val clickTrack = ClickTrack("Song", listOf(cue), loop = false)

        val decoded = format.decode(format.encode(listOf(clickTrack)))

        assertEquals(ClickTrackFileContent.ClickTracks(listOf(clickTrack)), decoded)
    }

    @Test
    fun `given click track without a name when decoding then only the mistake is explained`() {
        val text = """{"clickTracks":[{"cues":[$CUE],"loop":false}]}"""

        val error = assertIs<ClickTrackFileError.Mistake>(format.decode(text))

        assertEquals(null, error.clickTrackName)
        assertContains(error.details, "name")
    }

    private companion object {
        const val CUE = """{"bpm":{"value":120},"timeSignature":{"noteCount":4,"noteValue":4},"duration":{"type":"measures","value":1}}"""
    }
}
