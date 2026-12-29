package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class TempoArtworkTest : PlatformTest() {
    private val clickTrack = ClickTrack(
        name = "Song",
        cues = listOf(
            Cue(bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Time(10.seconds)),
            Cue(bpm = 90.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(20.seconds)),
        ),
        loop = false,
        tempoOffset = BeatsPerMinuteOffset(5),
    )

    @Test
    fun `given click track when making artwork then it shows the tempo and meter and place of the cue`() = runTest {
        val cueIndex = 1

        val artwork = clickTrack.cueArtwork(cueIndex)

        assertEquals(95.bpm, artwork.bpm)
        assertTrue(artwork.caption.endsWith("3/4"))
        assertEquals(1, artwork.strip?.cueIndex)
        assertEquals(2, artwork.strip?.segments?.size)
    }

    @Test
    fun `given polyrhythm when making artwork then it has no strip`() = runTest {
        val polyrhythm = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4)

        val artwork = polyrhythmArtwork(polyrhythm)

        assertEquals(80.bpm, artwork.bpm)
        assertNull(artwork.strip)
    }

    @Test
    fun `given strip when laying out its bars then they stay inside the insets and the current cue stands out`() = runTest {
        val strip = assertNotNull(clickTrack.cueArtwork(cueIndex = 0).strip)

        val bars = TempoArtworkDesign.stripBars(strip, side = 100.0)

        assertEquals(2, bars.size)
        assertEquals(9.0, bars.first().left, absoluteTolerance = 0.01)
        assertEquals(91.0, bars.last().left + bars.last().width, absoluteTolerance = 0.01)
        assertTrue(bars[0].left + bars[0].width < bars[1].left)
        assertNotEquals(bars[0].fillColor, bars[1].fillColor)
    }

    @Test
    fun `given gradual tempo change when laying out bars then the fill of its cue is sloped`() = runTest {
        val gradual = clickTrack.copy(cues = listOf(clickTrack.cues[0], clickTrack.cues[1].copy(endBpm = 120.bpm)))
        val strip = assertNotNull(gradual.cueArtwork(cueIndex = 0).strip)

        val bars = TempoArtworkDesign.stripBars(strip, side = 100.0)

        assertEquals(bars[0].fillStartTop, bars[0].fillEndTop)
        assertTrue(bars[1].fillStartTop > bars[1].fillEndTop)
        assertEquals(bars[0].fillEndTop, bars[1].fillEndTop, absoluteTolerance = 0.01)
    }
}
