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

    private fun file(cue: String = CUE, version: Int = 1, format: String = "click-track") =
        """{"format":"$format","version":$version,"clickTracks":[{"name":"Song","cues":[$cue]}]}"""

    @Test
    fun `given click tracks when encoding and decoding then they are the same`() {
        val clickTracks = PreMadeClickTracks.DATA + clickTrack

        val decoded = format.decode(format.encode(clickTracks))

        assertEquals(ClickTrackFileContent.ClickTracks(clickTracks), decoded)
    }

    @Test
    fun `given click track when encoding then the file has the documented shape`() {
        val clickTrack = ClickTrack("Song", listOf(DefaultCue.copy(name = "Intro")), loop = true)

        val text = format.encode(listOf(clickTrack))

        assertEquals(
            """
            {
              "format": "click-track",
              "version": 1,
              "clickTracks": [
                {
                  "name": "Song",
                  "loop": true,
                  "cues": [
                    {
                      "name": "Intro",
                      "tempo": 120,
                      "beatsPerBar": 4,
                      "beatNoteValue": 4,
                      "length": {
                        "bars": 1
                      }
                    }
                  ]
                }
              ]
            }
            """.trimIndent(),
            text,
        )
    }

    @Test
    fun `given minimal file with unknown fields when decoding then defaults are used`() {
        val text = "\uFEFF" + file(CUE.replace("{\"tempo\"", "{\"color\":\"red\",\"tempo\""))

        val decoded = format.decode(text)

        assertEquals(ClickTrackFileContent.ClickTracks(listOf(ClickTrack("Song", listOf(DefaultCue), loop = false))), decoded)
    }

    @Test
    fun `given file from newer version when decoding then it is recognized whatever it contains`() {
        val text = """{"format":"click-track","version":2,"clickTracks":"something else"}"""

        val decoded = format.decode(text)

        assertEquals(ClickTrackFileError.FromNewerVersion, decoded)
    }

    @Test
    fun `given file without format and version when decoding then its click tracks are read`() {
        val text = """{"clickTracks":[{"name":"Song","cues":[$CUE]}]}"""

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
        val texts = listOf("[]", "{}", "1", """{"name":"package"}""", file(format = "other"))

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
    fun `given click tracks with a mistake when decoding then the error says where and what it is`() {
        val cuePath = "clickTracks[0] → cues[0] → "
        val expectedDetails = mapOf(
            file(version = 0) to "version: 0 isn't a version",
            """{"format":"click-track","version":1}""" to "clickTracks is missing",
            """{"clickTracks":1}""" to "clickTracks: a list is expected",
            """{"clickTracks":[]}""" to "clickTracks: 0 items, but 1–1000 are allowed",
            """{"clickTracks":[1]}""" to "clickTracks[0] → an object is expected",
            """{"clickTracks":[{"cues":[$CUE]}]}""" to "clickTracks[0] → name is missing",
            """{"clickTracks":[{"name":"Song"}]}""" to "clickTracks[0] → cues is missing",
            file(cue = "") to "clickTracks[0] → cues: 0 items, but 1–2000 are allowed",
            file(List(2001) { CUE }.joinToString(",")) to "clickTracks[0] → cues: 2001 items, but 1–2000 are allowed",
            file("$CUE,{}") to "clickTracks[0] → cues[1] → tempo, beatsPerBar, beatNoteValue, length is missing",
            file(CUE.replace("120", "0")) to cuePath + "tempo: 0 isn't in 1–999",
            file(CUE.replace("120", "1000")) to cuePath + "tempo: 1000 isn't in 1–999",
            file(CUE.replace("\"beatsPerBar\":4", "\"beatsPerBar\":0")) to cuePath + "beatsPerBar: 0 isn't in 1–99",
            file(CUE.replace("\"beatNoteValue\":4", "\"beatNoteValue\":65")) to cuePath + "beatNoteValue: 65 isn't in 1–64",
            file(CUE.replace(BAR, "{}")) to cuePath + "length: exactly one of bars, beats and seconds is expected",
            file(CUE.replace(BAR, "{\"bars\":1,\"beats\":1}")) to cuePath + "length: exactly one of bars, beats and seconds is expected",
            file(CUE.replace(BAR, "{\"bars\":0}")) to cuePath + "length.bars: 0 isn't in 1–1000000",
        )

        val errors = expectedDetails.keys.associateWith(format::decode)

        assertEquals(expectedDetails.mapValues { ClickTrackFileError.InvalidClickTracks(it.value) }, errors)
    }

    @Test
    fun `given values of a wrong kind when decoding then the error names the field and no internal classes`() {
        val texts = mapOf(
            file(CUE.replace("120", "\"fast\"")) to "tempo",
            file(CUE.replace("120", "3000000000")) to "tempo",
            file(CUE.replace("\"tempo\"", "\"subdivision\":\"UNKNOWN\",\"tempo\"")) to "subdivision",
            file(CUE.replace(BAR, "{\"seconds\":-1}")) to "seconds",
            file(CUE.replace(BAR, "{\"seconds\":1e300}")) to "seconds",
        )

        val errors = texts.keys.associateWith(format::decode)

        errors.forEach { (text, error) ->
            val details = assertIs<ClickTrackFileError.InvalidClickTracks>(error).details
            assertContains(details, texts.getValue(text))
            assertFalse("com.vsevolodganin" in details || "\n" in details, details)
        }
    }

    @Test
    fun `given stored cue of zero length when encoding then the file can still be decoded`() {
        val cue = DefaultCue.copy(duration = CueDuration.Beats(0))

        val decoded = format.decode(format.encode(listOf(ClickTrack("Song", listOf(cue), loop = false))))

        val expected = ClickTrack("Song", listOf(DefaultCue.copy(duration = CueDuration.Beats(1))), loop = false)
        assertEquals(ClickTrackFileContent.ClickTracks(listOf(expected)), decoded)
    }

    private companion object {
        const val BAR = """{"bars":1}"""
        const val CUE = """{"tempo":120,"beatsPerBar":4,"beatNoteValue":4,"length":$BAR}"""
    }
}
