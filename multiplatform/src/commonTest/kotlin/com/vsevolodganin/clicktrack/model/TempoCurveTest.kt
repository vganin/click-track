package com.vsevolodganin.clicktrack.model

import com.vsevolodganin.clicktrack.player.PlayerEvent
import com.vsevolodganin.clicktrack.player.loop
import com.vsevolodganin.clicktrack.player.startingAt
import com.vsevolodganin.clicktrack.player.toPlayerEvents
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json

class TempoCurveTest {
    private fun cue(
        start: Int = 60,
        end: Int? = 180,
        duration: CueDuration = CueDuration.Beats(8),
        timeSignature: TimeSignature = TimeSignature(3, 4),
        pattern: NotePattern = NotePattern.STRAIGHT_X1,
    ) = Cue(bpm = start.bpm, endBpm = end?.bpm, timeSignature = timeSignature, duration = duration, pattern = pattern)

    private fun clickTrack(vararg cues: Cue, tempoOffset: Int = 0) =
        ClickTrack(name = "", cues = cues.toList(), loop = false, tempoOffset = BeatsPerMinuteOffset(tempoOffset))

    private fun assertClose(expected: Duration, actual: Duration) =
        assertTrue((expected - actual).absoluteValue < 1.microseconds, "Expected $expected but was $actual")

    private fun assertClose(expected: Double, actual: Double) =
        assertTrue(abs(expected - actual) < 1e-6, "Expected $expected but was $actual")

    private fun ClickTrack.clickTimes(): List<Duration> = toPlayerEvents().clickTimes()

    private fun Sequence<PlayerEvent>.clickTimes(startAt: Duration = Duration.ZERO): List<Duration> =
        runningFold(startAt) { time, event -> time + event.duration }.toList()

    private fun assertClose(expected: List<Duration>, actual: List<Duration>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (expectedTime, actualTime) -> assertClose(expectedTime, actualTime) }
    }

    @Test
    fun `given end tempo when computing duration then it follows the average tempo`() {
        val cues = listOf(cue(), cue(duration = CueDuration.Measures(2)), cue(duration = CueDuration.Time(5.seconds)))

        val durations = cues.map { it.durationAsTimeWithBpmOffset(BeatsPerMinuteOffset.ZERO) }

        assertEquals(listOf(4.seconds, 3.seconds, 5.seconds), durations)
    }

    @Test
    fun `given tempo offset when computing the curve then both tempos are shifted`() {
        val cue = cue(start = 60, end = 180)

        val curve = cue.tempoCurve(BeatsPerMinuteOffset(40))

        assertEquals(TempoCurve(start = 100.bpm, end = 220.bpm, duration = 3.seconds), curve)
    }

    @Test
    fun `given speeding up when reading beats then tempo grows evenly over time`() {
        val curve = cue().tempoCurve(BeatsPerMinuteOffset.ZERO)

        val beats = listOf(0, 1, 2, 4, 5).map { curve.beatsAt(it.seconds) }

        listOf(0.0, 1.25, 3.0, 8.0, 11.0).zip(beats).forEach { (expected, actual) -> assertClose(expected, actual) }
    }

    @Test
    fun `given slowing down when reading the tempo then it changes evenly between the two tempos`() {
        val curve = cue(start = 180, end = 60, duration = CueDuration.Time(4.seconds)).tempoCurve(BeatsPerMinuteOffset.ZERO)

        val tempos = listOf(-1, 0, 1, 2, 4, 5).map { curve.tempoAt(it.seconds) }

        assertEquals(listOf(180, 180, 150, 120, 60, 60), tempos.map { it.value })
    }

    @Test
    fun `given tempo offset when describing the tempo then both tempos include it`() {
        val cues = listOf(cue(end = null), cue(end = 60), cue(end = 180))

        val texts = cues.map { it.tempoText(BeatsPerMinuteOffset(10)) }

        assertEquals(listOf("70", "70", "70 → 190"), texts)
    }

    @Test
    fun `given any curve when converting time to beats and back then time is the same`() {
        val curves = listOf(60 to 180, 180 to 60, 1 to 999, 999 to 1, 119 to 120, 100 to 100).map { (start, end) ->
            cue(start, end, CueDuration.Time(10.seconds)).tempoCurve(BeatsPerMinuteOffset.ZERO)
        }
        val times = (-1..12).map { it.seconds }

        val converted = curves.map { curve -> times.map { curve.timeAt(curve.beatsAt(it)) } }

        converted.forEach { times.zip(it).forEach { (expected, actual) -> assertClose(expected, actual) } }
    }

    @Test
    fun `given speeding up when converting to events then clicks follow the tempo and fill the cue`() {
        val clickTrack = clickTrack(cue())
        val curve = clickTrack.cues.single().tempoCurve(BeatsPerMinuteOffset.ZERO)

        val clickTimes = clickTrack.clickTimes()

        assertEquals(9, clickTimes.size)
        clickTimes.forEachIndexed { beat, time -> assertClose(beat.toDouble(), curve.beatsAt(time)) }
        assertClose(2.seconds, clickTimes[3])
        assertEquals(clickTrack.durationInTime, clickTimes.last())
    }

    @Test
    fun `given many ramps when converting to events then every cue has its beats and exact duration`() {
        val tempos = listOf(1, 40, 97, 120, 333, 999)
        val clickTracks = tempos.flatMap { start ->
            tempos.map { end -> clickTrack(cue(start, end, CueDuration.Measures(50), pattern = NotePattern.STRAIGHT_X2)) }
        }

        val clickTimes = clickTracks.map { it.clickTimes() }

        assertEquals(List(clickTracks.size) { 301 }, clickTimes.map { it.size })
        assertEquals(clickTracks.map { it.durationInTime }, clickTimes.map { it.last() })
    }

    @Test
    fun `given slowing down for a time when converting to events then the last click is cut at the end`() {
        val clickTrack = clickTrack(cue(start = 180, end = 60, duration = CueDuration.Time(3.seconds)))

        val clickTimes = clickTrack.clickTimes()

        assertEquals(listOf(7, 3.seconds), listOf(clickTimes.size, clickTimes.last()))
    }

    @Test
    fun `given speeding up when starting in the middle then the remaining clicks keep their times`() {
        val clickTrack = clickTrack(cue())
        val startAt = 2.5.seconds

        val clickTimes = clickTrack.toPlayerEvents().startingAt(startAt).clickTimes(startAt)

        assertClose(listOf(startAt) + clickTrack.clickTimes().filter { it > startAt }, clickTimes)
    }

    @Test
    fun `given speeding up when looping then every iteration speeds up from the start tempo again`() {
        val clickTrack = clickTrack(cue())
        val iteration = clickTrack.clickTimes()

        val clickTimes = clickTrack.toPlayerEvents().loop(true).take(16).clickTimes()

        assertClose(iteration + iteration.drop(1).map { it + clickTrack.durationInTime }, clickTimes)
    }

    @Test
    fun `given end tempo equal to start when converting to events then they match a cue without it`() {
        val clickTracks = listOf(120, null).map { clickTrack(cue(start = 120, end = it, pattern = NotePattern.TRIPLET_X2)) }

        val clickTimes = clickTracks.map { it.clickTimes() }

        assertEquals(clickTimes[1], clickTimes[0])
    }

    @Test
    fun `given changing tempo when counting bars then bars follow the beats`() {
        val clickTrack = clickTrack(cue(end = null, duration = CueDuration.Beats(4)), cue(duration = CueDuration.Beats(8)))

        val bars = listOf(4, 5, 6, 7).map { clickTrack.barsAt(clickTrack.cueAt(it.seconds)!!) }

        assertEquals(listOf(1 to 3, 1 to 3, 2 to 3, 2 to 3), bars.map { it.current to it.count })
    }

    @Test
    fun `given changing tempo when looking for the start of a bar then it is where its first beat sounds`() {
        val clickTrack = clickTrack(cue(end = null, duration = CueDuration.Beats(4)), cue())

        val starts = (0..2).map { clickTrack.startOfBar(cueIndex = 1, bar = it) }

        val clickTimes = clickTrack.clickTimes()
        starts.forEachIndexed { bar, start -> assertClose(clickTimes[4 + bar * 3], start) }
    }

    @Test
    fun `given cue saved without end tempo when deserializing then its tempo is constant`() {
        val encoded = Json.encodeToString(cue(end = null))

        val decoded = Json.decodeFromString<Cue>(encoded)

        assertEquals(listOf(false, true), listOf("endBpm" in encoded, decoded.endBpm == null))
    }

    @Test
    fun `given cue with end tempo when serializing and deserializing then it is preserved`() {
        val cue = cue()

        val decoded = Json.decodeFromString<Cue>(Json.encodeToString(cue))

        assertEquals(cue, decoded)
    }
}
