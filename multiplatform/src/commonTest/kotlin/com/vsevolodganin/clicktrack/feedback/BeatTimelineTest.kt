package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class BeatTimelineTest {
    private fun cue(beats: Int, pattern: NotePattern = NotePattern.STRAIGHT_X1, accents: List<BeatAccent>? = null) = Cue(
        bpm = 60.bpm,
        timeSignature = TimeSignature(beats, 4),
        duration = CueDuration.Beats(beats),
        pattern = pattern,
        accents = accents,
    )

    private fun track(vararg cues: Cue, loop: Boolean = false) = ClickTrack(name = "Track", cues = cues.toList(), loop = loop)

    private fun List<Beat>.rounded() = map { it.at.inWholeMilliseconds to it.isStrong }

    @Test
    fun `given subdivided cue when reading beats then subdivisions are left out`() {
        val timeline = track(cue(beats = 3, pattern = NotePattern.STRAIGHT_X4)).beatTimeline()

        val beats = timeline.beatsFrom(Duration.ZERO).toList()

        assertEquals(listOf(0L to true, 1000L to false, 2000L to false), beats.rounded())
    }

    @Test
    fun `given accents when reading beats then muted ones are left out`() {
        val accents = listOf(BeatAccent.WEAK, BeatAccent.MUTED, BeatAccent.STRONG)
        val timeline = track(cue(beats = 3, pattern = NotePattern.STRAIGHT_X2, accents = accents)).beatTimeline()

        val beats = timeline.beatsFrom(Duration.ZERO).toList()

        assertEquals(listOf(0L to false, 2000L to true), beats.rounded())
    }

    @Test
    fun `given several cues when reading beats then every cue starts with a strong one`() {
        val timeline = track(cue(beats = 2), cue(beats = 1)).beatTimeline()

        val beats = timeline.beatsFrom(Duration.ZERO).toList()

        assertEquals(listOf(0L to true, 1000L to false, 2000L to true), beats.rounded())
    }

    @Test
    fun `given looped track when reading beats from a later loop then they go on`() {
        val timeline = track(cue(beats = 2), loop = true).beatTimeline()

        val beats = timeline.beatsFrom(4500.milliseconds).take(3).toList()

        assertEquals(listOf(5000L to false, 6000L to true, 7000L to false), beats.rounded())
    }

    @Test
    fun `given track without loop when reading beats past the end then there are none`() {
        val timeline = track(cue(beats = 2)).beatTimeline()

        val beats = timeline.beatsFrom(3.seconds).toList()

        assertEquals(emptyList(), beats)
    }

    @Test
    fun `given gradual tempo change when reading beats then every beat is at its place on the curve`() {
        val cue = cue(beats = 6, pattern = NotePattern.STRAIGHT_X2).copy(endBpm = 120.bpm)
        val timeline = track(cue).beatTimeline()

        val beats = timeline.beatsFrom(Duration.ZERO).toList()

        val curve = cue.tempoCurve(BeatsPerMinuteOffset(0))
        assertEquals(List(6) { beat -> curve.timeAt(beat.toDouble()).inWholeMilliseconds to (beat == 0) }, beats.rounded())
    }

    @Test
    fun `given gradual tempo change when reading beats of the count in then they keep the start tempo`() {
        val timeline = track(cue(beats = 2).copy(endBpm = 120.bpm)).beatTimeline(countInBars = 1)

        val beats = timeline.beatsFrom((-2).seconds).take(3).toList()

        assertEquals(listOf(-2000L to true, -1000L to false, 0L to true), beats.rounded())
    }

    @Test
    fun `given count in when reading beats from a negative position then its beats lead into the track`() {
        val timeline = track(cue(beats = 2, pattern = NotePattern.STRAIGHT_X2)).beatTimeline(countInBars = 2)

        val beats = timeline.beatsFrom((-2500).milliseconds).toList()

        assertEquals(listOf(-2000L to true, -1000L to false, 0L to true, 1000L to false), beats.rounded())
    }

    @Test
    fun `given count in when reading beats from the start of the track then the count in is left out`() {
        val timeline = track(cue(beats = 2)).beatTimeline(countInBars = 1)

        val beats = timeline.beatsFrom(Duration.ZERO).toList()

        assertEquals(listOf(0L to true, 1000L to false), beats.rounded())
    }

    @Test
    fun `given polyrhythm when reading beats then every hit is there and the first layer is strong`() {
        val timeline = TwoLayerPolyrhythm(bpm = 60.bpm, layer1 = 3, layer2 = 2).beatTimeline()

        val beats = timeline.beatsFrom(Duration.ZERO).take(5).toList()

        assertEquals(listOf(0L to true, 1000L to true, 1500L to false, 2000L to true, 3000L to true), beats.rounded())
    }
}
