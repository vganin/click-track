package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundType.STRONG
import com.vsevolodganin.clicktrack.model.ClickSoundType.WEAK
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

class PlayerEventTest {
    @Test
    fun `given count in bars when building count in then first cue bars are clicked with strong downbeats`() {
        val clickTrack =
            ClickTrack(name = "", cues = listOf(cue(CueDuration.Measures(1)).copy(timeSignature = TimeSignature(3, 4))), loop = false)

        val events = clickTrack.countInPlayerEvents(bars = 2)

        assertEquals(
            listOf(STRONG, WEAK, WEAK, STRONG, WEAK, WEAK).map { 1.seconds to it },
            events.simplified(),
        )
    }

    @Test
    fun `given tempo offset when building count in then beats follow the offset tempo`() {
        val clickTrack =
            ClickTrack(name = "", cues = listOf(cue(CueDuration.Measures(1))), loop = false, tempoOffset = BeatsPerMinuteOffset(60))

        val events = clickTrack.countInPlayerEvents(bars = 1)

        assertEquals(List(4) { 500.milliseconds }, events.map { it.duration }.toList())
    }

    @Test
    fun `given zero bars when building count in then there are no events`() {
        val clickTrack = ClickTrack(name = "", cues = listOf(cue(CueDuration.Measures(1))), loop = false)

        val events = clickTrack.countInPlayerEvents(bars = 0)

        assertEquals(0, events.count())
    }

    @Test
    fun `given one measure cue when converting to events then strong beat is followed by weak beats`() {
        val cue = cue(CueDuration.Measures(1))

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(listOf(1.seconds to STRONG, 1.seconds to WEAK, 1.seconds to WEAK, 1.seconds to WEAK), events.simplified())
    }

    @Test
    fun `given cue longer than measure when converting to events then measure is cycled`() {
        val cue = cue(CueDuration.Beats(6))

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(listOf(STRONG, WEAK, WEAK, WEAK, STRONG, WEAK), events.map { it.soundType }.toList())
    }

    @Test
    fun `given time cue not aligned to beats when converting to events then last event is trimmed`() {
        val cue = cue(CueDuration.Time(2500.milliseconds))

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(listOf(1.seconds to STRONG, 1.seconds to WEAK, 500.milliseconds to WEAK), events.simplified())
    }

    @Test
    fun `given tempo offset when converting to events then events are shortened`() {
        val cue = cue(CueDuration.Beats(2))

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset(60))

        assertEquals(listOf(500.milliseconds to STRONG, 500.milliseconds to WEAK), events.simplified())
    }

    @Test
    fun `given subdivision pattern when converting to events then weak beats are added between beats`() {
        val cue = cue(CueDuration.Beats(1), pattern = NotePattern.STRAIGHT_X2)

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(listOf(500.milliseconds to STRONG, 500.milliseconds to WEAK), events.simplified())
    }

    @Test
    fun `given accents when converting to events then each beat uses its accent`() {
        val cue = cue(CueDuration.Measures(1), accents = listOf(BeatAccent.WEAK, BeatAccent.STRONG, BeatAccent.MUTED, BeatAccent.WEAK))

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(listOf(1.seconds to WEAK, 1.seconds to STRONG, 1.seconds to null, 1.seconds to WEAK), events.simplified())
    }

    @Test
    fun `given accented beat with subdivision when converting to events then only beat start is strong`() {
        val cue = cue(CueDuration.Beats(2), pattern = NotePattern.STRAIGHT_X2, accents = List(4) { BeatAccent.STRONG })

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(
            listOf(500.milliseconds to STRONG, 500.milliseconds to WEAK, 500.milliseconds to STRONG, 500.milliseconds to WEAK),
            events.simplified(),
        )
    }

    @Test
    fun `given muted beat with subdivision when converting to events then whole beat is silent`() {
        val accents = listOf(BeatAccent.MUTED, BeatAccent.WEAK, BeatAccent.WEAK, BeatAccent.WEAK)
        val cue = cue(CueDuration.Beats(2), pattern = NotePattern.STRAIGHT_X2, accents = accents)

        val events = cue.toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(
            listOf(500.milliseconds to null, 500.milliseconds to null, 500.milliseconds to WEAK, 500.milliseconds to WEAK),
            events.simplified(),
        )
    }

    @Test
    fun `given default accents when converting to events then events match events without accents`() {
        val pattern = NotePattern.TRIPLET_X2

        val accented = cue(
            CueDuration.Measures(1),
            pattern = pattern,
            accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK),
        ).toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        assertEquals(
            cue(CueDuration.Measures(1), pattern = pattern).toPlayerEvents(BeatsPerMinuteOffset.ZERO).simplified(),
            accented.simplified(),
        )
    }

    @Test
    fun `given click track with offset when converting to events then cues are concatenated with offset`() {
        val clickTrack = ClickTrack(
            name = "",
            cues = listOf(cue(CueDuration.Beats(1)), cue(CueDuration.Beats(2))),
            loop = false,
            tempoOffset = BeatsPerMinuteOffset(60),
        )

        val events = clickTrack.toPlayerEvents()

        assertEquals(listOf(500.milliseconds to STRONG, 500.milliseconds to STRONG, 500.milliseconds to WEAK), events.simplified())
    }

    @Test
    fun `given three against two polyrhythm when converting to events then layers are interleaved`() {
        val polyrhythm = TwoLayerPolyrhythm(60.bpm, 3, 2)

        val events = polyrhythm.toPlayerEvents()

        assertEquals(
            listOf(1.seconds to STRONG, 500.milliseconds to STRONG, 500.milliseconds to WEAK, 1.seconds to STRONG),
            events.simplified(),
        )
    }

    @Test
    fun `given unplayable polyrhythm when converting to events then there are none`() {
        val polyrhythm = TwoLayerPolyrhythm(60.bpm, 0, 2)

        val events = polyrhythm.toPlayerEvents()

        assertEquals(emptyList(), events.toList())
    }

    @Test
    fun `given events when starting in the middle of event then passed events are dropped and delay is added`() {
        val events = cue(CueDuration.Measures(1)).toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        val started = events.startingAt(1500.milliseconds)

        assertEquals(listOf(500.milliseconds to null, 1.seconds to WEAK, 1.seconds to WEAK), started.simplified())
    }

    @Test
    fun `given events when starting at zero then all events are kept after empty delay`() {
        val events = cue(CueDuration.Beats(2)).toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        val started = events.startingAt(Duration.ZERO)

        assertEquals(listOf(Duration.ZERO to null, 1.seconds to STRONG, 1.seconds to WEAK), started.simplified())
    }

    @Test
    fun `given events when not looping then events are played once`() {
        val events = cue(CueDuration.Beats(2)).toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        val played = events.loop(false)

        assertEquals(2, played.count())
    }

    @Test
    fun `given events when looping then events repeat`() {
        val events = cue(CueDuration.Beats(2)).toPlayerEvents(BeatsPerMinuteOffset.ZERO)

        val played = events.loop(true)

        assertEquals(listOf(STRONG, WEAK, STRONG, WEAK, STRONG), played.take(5).map { it.soundType }.toList())
    }

    @Test
    fun `given event when copying with new duration then sound type is kept`() {
        val event = PlayerEvent(1.seconds, STRONG)

        val copy = event.copy(duration = 2.seconds)

        assertEquals(2.seconds to STRONG, copy.duration to copy.soundType)
    }

    @Test
    fun `given event when copying with new sound type then duration is kept`() {
        val event = PlayerEvent(1.seconds, STRONG)

        val copy = event.copy(soundType = null)

        assertEquals(1.seconds to null, copy.duration to copy.soundType)
    }

    private fun cue(duration: CueDuration, pattern: NotePattern = NotePattern.STRAIGHT_X1, accents: List<BeatAccent>? = null) = Cue(
        bpm = 60.bpm,
        timeSignature = TimeSignature(4, 4),
        duration = duration,
        pattern = pattern,
        accents = accents,
    )

    private fun Sequence<PlayerEvent>.simplified(): List<Pair<Duration, ClickSoundType?>> = map { it.duration to it.soundType }.toList()
}
