package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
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
            Cue("Intro", 90.bpm, TimeSignature(7, 8), CueDuration.Measures(4), NotePattern.TRIPLET_X2),
            Cue(null, 120.bpm, TimeSignature(4, 4), CueDuration.Beats(3), accents = listOf(BeatAccent.WEAK, BeatAccent.MUTED)),
            Cue("End", 999.bpm, TimeSignature(3, 4), CueDuration.Time(12345.milliseconds)),
        ),
        loop = true,
        tempoOffset = BeatsPerMinuteOffset(-5),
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
    fun `given minimal file with a byte order mark when decoding then defaults are used`() {
        val text = "\uFEFF" + file()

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
    fun `given too long text when decoding then it is too large`() {
        val text = " ".repeat(ClickTrackFileFormat.MAX_FILE_SIZE + 1)

        val error = format.decode(text)

        assertEquals(ClickTrackFileError.TooLarge, error)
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
    fun `given file with a wrong value when decoding then the error names the click track and the value`() {
        val cues = mapOf(
            CUE.replace("120", "1000") to WrongValue.TEMPO,
            CUE.replace("120", "0") to WrongValue.TEMPO,
            CUE.replace("120", "\"fast\"") to WrongValue.TEMPO,
            CUE.replace("\"noteCount\":4", "\"noteCount\":100") to WrongValue.TIME_SIGNATURE,
            CUE.replace("\"noteValue\":4", "\"noteValue\":0") to WrongValue.TIME_SIGNATURE,
            CUE.replace("\"noteValue\":4", "\"noteDuration\":65") to WrongValue.TIME_SIGNATURE,
            "" to WrongValue.LENGTH,
            CUE.replace("\"value\":1}", "\"value\":0}") to WrongValue.LENGTH,
            CUE.replace("\"value\":1}", "\"value\":-1}") to WrongValue.LENGTH,
            CUE.replace("\"value\":1}", "\"value\":2000000000}") to WrongValue.LENGTH,
            CUE.replace("\"measures\",\"value\":1}", "\"time\",\"value\":-1}") to WrongValue.LENGTH,
            CUE.replace("\"measures\",\"value\":1}", "\"time\",\"value\":1e300}") to WrongValue.LENGTH,
            CUE.replace("{\"bpm\"", "{\"name\":\"${"a".repeat(500_000)}\",\"bpm\"") to WrongValue.SIZE,
        )

        val errors = cues.keys.associateWith { format.decode(file(it)) }

        errors.forEach { (cue, error) ->
            assertEquals(ClickTrackFileError.InvalidClickTrack("Song", cues.getValue(cue)), error, cue.take(300))
        }
    }

    @Test
    fun `given file with several click tracks when one has a wrong tempo then that one is named`() {
        val right = """{"name":"Right","cues":[$CUE],"loop":false}"""
        val wrong = """{"name":"Wrong","cues":[$CUE,${CUE.replace("120", "1000")}],"loop":false}"""

        val error = format.decode("""{"clickTracks":[$right,$wrong]}""")

        assertEquals(ClickTrackFileError.InvalidClickTrack("Wrong", WrongValue.TEMPO), error)
    }

    @Test
    fun `given click track without a name when its tempo is wrong then its number is shown`() {
        val wrong = """{"name":" ","cues":[${CUE.replace("120", "1000")}],"loop":false}"""

        val error = format.decode("""{"clickTracks":[$wrong]}""")

        assertEquals(ClickTrackFileError.InvalidClickTrack("#1", WrongValue.TEMPO), error)
    }

    @Test
    fun `given file with a missing field when decoding then the mistake is explained`() {
        val text = """{"clickTracks":[{"name":"Song","loop":false}]}"""

        val error = format.decode(text)

        assertContains(assertIs<ClickTrackFileError.Mistake>(error).details, "cues")
    }

    @Test
    fun `given file with too many click tracks when decoding then it is refused`() {
        val clickTracks = List(1001) { """{"name":"Song","cues":[$CUE],"loop":false}""" }

        val error = format.decode("""{"clickTracks":$clickTracks}""")

        assertEquals(ClickTrackFileError.TooManyClickTracks, error)
    }

    private companion object {
        const val CUE = """{"bpm":{"value":120},"timeSignature":{"noteCount":4,"noteValue":4},"duration":{"type":"measures","value":1}}"""
    }
}
