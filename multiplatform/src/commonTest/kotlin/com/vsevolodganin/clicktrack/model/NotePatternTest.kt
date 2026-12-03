package com.vsevolodganin.clicktrack.model

import com.vsevolodganin.clicktrack.utils.math.Rational
import com.vsevolodganin.clicktrack.utils.math.ZERO
import com.vsevolodganin.clicktrack.utils.math.over
import com.vsevolodganin.clicktrack.utils.math.plus
import kotlin.test.Test
import kotlin.test.assertEquals

class NotePatternTest {
    @Test
    fun `given all patterns when summing event lengths then each spans the length of its group`() {
        val patterns = NotePattern.entries

        val lengths = patterns.associateWith { pattern -> pattern.events.fold(Rational.ZERO) { acc, event -> acc + event.length } }

        lengths.forEach { (pattern, length) ->
            val expected = when (pattern.group) {
                NotePatternGroup.STRAIGHT, NotePatternGroup.DISPLACED -> 1 over 1
                NotePatternGroup.TRIPLET -> 2 over 3
                NotePatternGroup.QUINTUPLET -> 4 over 5
                NotePatternGroup.SEPTUPLET -> 4 over 7
            }
            assertEquals(expected, length, pattern.name)
        }
    }

    @Test
    fun `given non displaced patterns when reading events then all are notes`() {
        val patterns = NotePattern.entries.filter { it.group != NotePatternGroup.DISPLACED }

        val types = patterns.flatMap { pattern -> pattern.events.map { it.type } }.toSet()

        assertEquals(setOf(NoteEvent.Type.NOTE), types)
    }

    @Test
    fun `given filled patterns when counting events then count matches multiplier`() {
        val patterns = listOf(
            NotePattern.STRAIGHT_X1,
            NotePattern.STRAIGHT_X32,
            NotePattern.TRIPLET_X16,
            NotePattern.QUINTUPLET_X8,
            NotePattern.SEPTUPLET_X8,
        )

        val counts = patterns.map { it.events.size }

        assertEquals(listOf(1, 32, 16, 8, 8), counts)
    }

    @Test
    fun `given displaced pattern when reading events then rests and notes alternate`() {
        val pattern = NotePattern.DISPLACED_X2

        val events = pattern.events

        assertEquals(
            listOf(
                NoteEvent(1 over 4, NoteEvent.Type.REST),
                NoteEvent(1 over 4, NoteEvent.Type.NOTE),
                NoteEvent(1 over 4, NoteEvent.Type.REST),
                NoteEvent(1 over 4, NoteEvent.Type.NOTE),
            ),
            events,
        )
    }

    @Test
    fun `given largest displaced pattern when counting events then there are two events per multiplier`() {
        val pattern = NotePattern.DISPLACED_X16

        val count = pattern.events.size

        assertEquals(32, count)
    }
}
