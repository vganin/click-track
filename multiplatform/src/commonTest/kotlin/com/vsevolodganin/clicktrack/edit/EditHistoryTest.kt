package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class EditHistoryTest {
    private val timeSource = TestTimeSource()
    private val history = EditHistory(timeSource)

    private fun state(name: String) = EditClickTrackState(
        name = name,
        loop = false,
        tempoOffset = BeatsPerMinuteOffset.ZERO,
        cues = emptyList(),
    )

    @Test
    fun `given no changes when undoing then nothing is returned`() {
        val previous = history.undo()

        assertNull(previous)
        assertEquals(false, history.canUndo.value)
    }

    @Test
    fun `given quick changes of the same field when undoing then they are undone together`() {
        history.record(state("a"), EditChange.Name)
        timeSource += 500.milliseconds
        history.record(state("b"), EditChange.Name)
        timeSource += 500.milliseconds
        history.record(state("c"), EditChange.Name)

        val previous = history.undo()

        assertEquals("a", previous?.name)
        assertEquals(false, history.canUndo.value)
    }

    @Test
    fun `given slow changes of the same field when undoing then only the last one is undone`() {
        history.record(state("a"), EditChange.Name)
        timeSource += 700.milliseconds
        history.record(state("b"), EditChange.Name)

        val previous = history.undo()

        assertEquals("b", previous?.name)
        assertEquals(true, history.canUndo.value)
    }

    @Test
    fun `given quick changes of different cues when undoing then only the last one is undone`() {
        history.record(state("a"), EditChange.CueBpm("1"))
        history.record(state("b"), EditChange.CueBpm("2"))

        val previous = history.undo()

        assertEquals("b", previous?.name)
    }

    @Test
    fun `given quick single changes when undoing then only the last one is undone`() {
        history.record(state("a"), EditChange.Single)
        history.record(state("b"), EditChange.Single)

        val previous = history.undo()

        assertEquals("b", previous?.name)
    }

    @Test
    fun `given slow drag when undoing then the whole drag is undone`() {
        history.record(state("a"), EditChange.Move)
        timeSource += 5000.milliseconds
        history.record(state("b"), EditChange.Move)
        history.finishMove()

        val previous = history.undo()

        assertEquals("a", previous?.name)
    }

    @Test
    fun `given two drags when undoing then only the last one is undone`() {
        history.record(state("a"), EditChange.Move)
        history.finishMove()
        history.record(state("b"), EditChange.Move)
        history.finishMove()

        val previous = history.undo()

        assertEquals("b", previous?.name)
    }

    @Test
    fun `given more changes than the limit when undoing all then the oldest ones are dropped`() {
        repeat(105) { history.record(state("$it"), EditChange.Single) }

        val undone = generateSequence { history.undo() }.toList()

        assertEquals(100, undone.size)
        assertEquals("5", undone.last().name)
    }

    @Test
    fun `given checkpoint when undoing later changes then nothing is left to undo to it`() {
        history.record(state("a"), EditChange.Single)
        history.setCheckpoint()
        history.record(state("b"), EditChange.Single)

        val previous = history.undo()

        assertEquals("b", previous?.name)
        assertEquals(false, history.canUndoToCheckpoint.value)
        assertEquals(true, history.canUndo.value)
    }

    @Test
    fun `given checkpoint between quick changes of the same field when undoing then only the later one is undone`() {
        history.record(state("a"), EditChange.Name)
        history.setCheckpoint()
        history.record(state("b"), EditChange.Name)

        val previous = history.undo()

        assertEquals("b", previous?.name)
    }
}
