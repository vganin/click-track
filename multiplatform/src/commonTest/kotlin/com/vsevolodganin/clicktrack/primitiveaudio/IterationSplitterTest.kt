package com.vsevolodganin.clicktrack.primitiveaudio

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class IterationSplitterTest {
    @Test
    fun `given chunk inside iteration when splitting then it stays whole`() {
        val splitter = IterationSplitter(iterationFrames = 10, startingAtFrame = 0)

        val parts = splitter.split(FloatArray(4))

        assertEquals(listOf(4 to false), parts.simplified())
    }

    @Test
    fun `given iteration end inside chunk when splitting then chunk is cut there`() {
        val splitter = IterationSplitter(iterationFrames = 3, startingAtFrame = 1)

        val parts = splitter.split(floatArrayOf(1f, 2f, 3f, 4f))

        assertEquals(listOf(2 to true, 2 to false), parts.simplified())
        assertContentEquals(floatArrayOf(1f, 2f), parts[0].samples)
        assertContentEquals(floatArrayOf(3f, 4f), parts[1].samples)
    }

    @Test
    fun `given several iterations inside chunk when splitting then every end is reported`() {
        val splitter = IterationSplitter(iterationFrames = 3, startingAtFrame = 0)

        val parts = splitter.split(FloatArray(8))

        assertEquals(listOf(3 to true, 3 to true, 2 to false), parts.simplified())
    }

    @Test
    fun `given iteration continued by next chunk when splitting then its end is counted across chunks`() {
        val splitter = IterationSplitter(iterationFrames = 6, startingAtFrame = 0)

        val parts = List(3) { splitter.split(FloatArray(4)).simplified() }

        assertEquals(listOf(listOf(4 to false), listOf(2 to true, 2 to false), listOf(4 to true)), parts)
    }

    @Test
    fun `given last chunk shorter than rest of iteration when splitting then it stays whole`() {
        val splitter = IterationSplitter(iterationFrames = 498_071, startingAtFrame = 441_000)

        val parts = splitter.split(FloatArray(57_064))

        assertEquals(listOf(57_064 to false), parts.simplified())
    }

    @Test
    fun `given start at iteration end when splitting then next iteration is counted`() {
        val splitter = IterationSplitter(iterationFrames = 3, startingAtFrame = 3)

        val parts = splitter.split(FloatArray(3))

        assertEquals(listOf(3 to true), parts.simplified())
    }

    private fun List<IterationSplitter.Part>.simplified() = map { it.samples.size to it.endsIteration }
}
