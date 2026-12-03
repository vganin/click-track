package com.vsevolodganin.clicktrack.model

import com.vsevolodganin.clicktrack.utils.math.Rational
import com.vsevolodganin.clicktrack.utils.math.ZERO
import com.vsevolodganin.clicktrack.utils.math.over
import kotlin.test.Test
import kotlin.test.assertEquals

class AbstractPolyrhythmTest {
    @Test
    fun `given three against two when building polyrhythm then columns interleave both layers`() {
        val pattern1 = notes(3, 1 over 3)
        val pattern2 = notes(2, 1 over 2)

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(
            AbstractPolyrhythm(
                columns = listOf(
                    AbstractPolyrhythm.Column(listOf(0, 1), 1 over 3),
                    AbstractPolyrhythm.Column(listOf(0), 1 over 6),
                    AbstractPolyrhythm.Column(listOf(1), 1 over 6),
                    AbstractPolyrhythm.Column(listOf(0), 1 over 3),
                ),
                untilFirst = Rational.ZERO,
            ),
            actual,
        )
    }

    @Test
    fun `given two against three when building polyrhythm then layer order is mirrored`() {
        val pattern1 = notes(2, 1 over 2)
        val pattern2 = notes(3, 1 over 3)

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(listOf(listOf(0, 1), listOf(1), listOf(0), listOf(1)), actual.columns.map { it.indices })
    }

    @Test
    fun `given patterns of different length when building polyrhythm then shorter one is repeated`() {
        val pattern1 = notes(1, 1 over 1)
        val pattern2 = notes(1, 2 over 1)

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(
            listOf(
                AbstractPolyrhythm.Column(listOf(0, 1), 1 over 1),
                AbstractPolyrhythm.Column(listOf(0), 1 over 1),
            ),
            actual.columns,
        )
    }

    @Test
    fun `given pattern starting with rest when building polyrhythm then other layer comes first`() {
        val pattern1 = NotePattern.DISPLACED_X1.events
        val pattern2 = NotePattern.STRAIGHT_X1.events

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(
            AbstractPolyrhythm(
                columns = listOf(
                    AbstractPolyrhythm.Column(listOf(1), 1 over 2),
                    AbstractPolyrhythm.Column(listOf(0), 1 over 2),
                ),
                untilFirst = Rational.ZERO,
            ),
            actual,
        )
    }

    @Test
    fun `given both patterns starting with rest when building polyrhythm then rest is reported as initial offset`() {
        val pattern = listOf(NoteEvent(1 over 2, NoteEvent.Type.REST), NoteEvent(1 over 2, NoteEvent.Type.NOTE))

        val actual = AbstractPolyrhythm(pattern, pattern)

        assertEquals(
            AbstractPolyrhythm(
                columns = listOf(AbstractPolyrhythm.Column(listOf(0, 1), 1 over 2)),
                untilFirst = 1 over 2,
            ),
            actual,
        )
    }

    @Test
    fun `given rest between notes when building polyrhythm then rest extends previous note`() {
        val pattern1 = listOf(
            NoteEvent(1 over 4, NoteEvent.Type.NOTE),
            NoteEvent(1 over 4, NoteEvent.Type.REST),
            NoteEvent(1 over 2, NoteEvent.Type.NOTE),
        )
        val pattern2 = notes(1, 1 over 1)

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(
            listOf(
                AbstractPolyrhythm.Column(listOf(0, 1), 1 over 2),
                AbstractPolyrhythm.Column(listOf(0), 1 over 2),
            ),
            actual.columns,
        )
    }

    @Test
    fun `given empty pattern when building polyrhythm then it is empty`() {
        val pattern1 = emptyList<NoteEvent>()
        val pattern2 = notes(2, 1 over 2)

        val actual = AbstractPolyrhythm(pattern1, pattern2)

        assertEquals(AbstractPolyrhythm(emptyList(), Rational.ZERO), actual)
    }

    private fun notes(count: Int, length: Rational) = List(count) { NoteEvent(length, NoteEvent.Type.NOTE) }
}
