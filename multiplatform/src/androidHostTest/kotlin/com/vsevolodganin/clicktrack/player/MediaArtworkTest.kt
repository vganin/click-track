package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.metronome.metronomeClickTrack
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.TwoLayerPolyrhythm
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.testutil.PlatformTest
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MediaArtworkTest : PlatformTest() {
    private val loader = MediaArtworkLoader()
    private val artwork = PlayerArtwork(
        tempo = TempoArtwork(bpm = 120.bpm, caption = "BPM, 4/4", strip = null),
        shape = TempoArtwork.Strip(emptyList(), cueIndex = 0),
    )

    @Test
    fun `given drawn artwork when loading the same one then it is not drawn again`() = runTest {
        val drawn = loader.load(artwork)

        val image = loader.load(artwork.copy())

        assertSame(drawn, image)
    }

    @Test
    fun `given drawn artwork when loading another tempo then it is drawn anew`() = runTest {
        val drawn = loader.load(artwork)

        val image = loader.load(artwork.copy(tempo = artwork.tempo.copy(bpm = 125.bpm)))

        assertNotSame(drawn, image)
        assertEquals(512, image.bitmap.width)
        assertEquals(512, image.bitmap.height)
    }

    @Test
    fun `given drawn artwork when session decodes its data then it gets the bitmap at once`() = runTest {
        val drawn = loader.load(artwork)

        val decoded = loader.decodeBitmap(drawn.data.copyOf())

        assertSame(drawn.bitmap, decoded.get())
    }

    @Test
    fun `given metronome accents when making artwork then beats have their heights`() = runTest {
        val metronome = metronomeClickTrack(
            name = "Metronome",
            bpm = 90.bpm,
            pattern = NotePattern.STRAIGHT_X1,
            timeSignature = TimeSignature(3, 4),
            accents = listOf(BeatAccent.STRONG, BeatAccent.MUTED, BeatAccent.WEAK),
        )

        val shape = metronomePlayerArtwork(metronome).shape

        assertEquals(listOf(1f, 0f, 0.45f), shape.segments.map { it.fillLevel })
    }

    @Test
    fun `given polyrhythm when making artwork then every hit of both layers has a bar`() = runTest {
        val polyrhythm = TwoLayerPolyrhythm(bpm = 80.bpm, layer1 = 3, layer2 = 4)

        val shape = polyrhythmPlayerArtwork(polyrhythm).shape

        assertEquals(6, shape.segments.size)
        assertEquals(1f, shape.segments.last().end)
    }
}
