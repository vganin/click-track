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
import kotlin.test.assertEquals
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

        assertEquals(ClickTrackFileContent.FromNewerVersion, decoded)
    }

    @Test
    fun `given foreign or damaged files when decoding then they are invalid`() {
        val texts = listOf(
            "",
            "not json",
            "[]",
            "{}",
            file().dropLast(3),
            file(format = "other"),
            file(version = 0),
            file(cue = ""),
            """{"format":"click-track","version":1,"clickTracks":[]}""",
            file(CUE.replace("120", "0")),
            file(CUE.replace("120", "1000")),
            file(CUE.replace("\"beatsPerBar\":4", "\"beatsPerBar\":0")),
            file(CUE.replace("\"beatsPerBar\":4", "\"beatsPerBar\":2000000000")),
            file(CUE.replace("{\"bars\":1}", "{}")),
            file(CUE.replace("{\"bars\":1}", "{\"bars\":0}")),
            file(CUE.replace("{\"bars\":1}", "{\"bars\":1,\"beats\":1}")),
            file(CUE.replace("{\"bars\":1}", "{\"seconds\":-1}")),
            file(CUE.replace("{\"bars\":1}", "{\"seconds\":1e300}")),
            file(CUE.replace("\"tempo\"", "\"subdivision\":\"UNKNOWN\",\"tempo\"")),
            file(List(2001) { CUE }.joinToString(",")),
        )

        val decoded = texts.associateWith(format::decode)

        assertEquals(texts.associateWith { ClickTrackFileContent.Invalid }, decoded)
    }

    @Test
    fun `given stored cue of zero length when encoding then the file can still be decoded`() {
        val cue = DefaultCue.copy(duration = CueDuration.Beats(0))

        val decoded = format.decode(format.encode(listOf(ClickTrack("Song", listOf(cue), loop = false))))

        val expected = ClickTrack("Song", listOf(DefaultCue.copy(duration = CueDuration.Beats(1))), loop = false)
        assertEquals(ClickTrackFileContent.ClickTracks(listOf(expected)), decoded)
    }

    private companion object {
        const val CUE = """{"tempo":120,"beatsPerBar":4,"beatNoteValue":4,"length":{"bars":1}}"""
    }
}
