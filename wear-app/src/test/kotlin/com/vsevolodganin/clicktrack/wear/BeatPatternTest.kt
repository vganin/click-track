package com.vsevolodganin.clicktrack.wear

import com.vsevolodganin.clicktrack.model.BeatAccent.STRONG
import com.vsevolodganin.clicktrack.model.BeatAccent.WEAK
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class BeatPatternTest {
    @Test
    fun `given three against two when its beats are listed then shared beats are strong and not repeated`() {
        val pattern = BeatPattern.polyrhythm(TwoLayerPolyrhythm(120.bpm, layer1 = 3, layer2 = 2))

        val beats = pattern.beats(1500.milliseconds)

        assertEquals(
            listOf(
                Beat(0.milliseconds, STRONG),
                Beat(500.milliseconds, STRONG),
                Beat(750.milliseconds, WEAK),
                Beat(1000.milliseconds, STRONG),
            ),
            beats,
        )
    }

    @Test
    fun `given a click track when its beats are listed then each cue has its own tempo and starts with a strong beat`() {
        val clickTrack = ClickTrack(
            name = "Song",
            cues = listOf(
                Cue(bpm = 120.bpm, timeSignature = TimeSignature(2, 4), duration = CueDuration.Beats(3)),
                Cue(bpm = 60.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(1500.milliseconds)),
            ),
            loop = false,
        )

        val beats = BeatPattern.clickTrack(clickTrack).beats(clickTrack.durationInTime)

        assertEquals(
            listOf(
                Beat(0.milliseconds, STRONG),
                Beat(500.milliseconds, WEAK),
                Beat(1000.milliseconds, STRONG),
                Beat(1500.milliseconds, STRONG),
                Beat(2500.milliseconds, WEAK),
            ),
            beats,
        )
    }

    @Test
    fun `given weak beats too close to strong ones when blurred beats are dropped then only distinct ones stay`() {
        val beats = listOf(
            Beat(0.milliseconds, STRONG),
            Beat(40.milliseconds, WEAK),
            Beat(200.milliseconds, WEAK),
            Beat(240.milliseconds, WEAK),
            Beat(400.milliseconds, STRONG),
            Beat(570.milliseconds, WEAK),
        )

        val result = beats.withoutBlurredBeats(600.milliseconds)

        assertEquals(listOf(0, 200, 400).map { it.milliseconds }, result.map { it.time })
    }
}
