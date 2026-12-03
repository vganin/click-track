package com.vsevolodganin.clicktrack.utils.collection

import com.vsevolodganin.clicktrack.utils.collection.immutable.move
import com.vsevolodganin.clicktrack.utils.collection.immutable.remove
import com.vsevolodganin.clicktrack.utils.collection.immutable.replace
import com.vsevolodganin.clicktrack.utils.collection.sequence.prefetch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CollectionsTest {
    @Test
    fun `given list when iterating round robin then elements cycle infinitely`() {
        val iterator = listOf(1, 2, 3).toRoundRobin().iterator()

        val taken = List(7) { iterator.next() }

        assertEquals(listOf(1, 2, 3, 1, 2, 3, 1), taken)
        assertTrue(iterator.hasNext())
    }

    @Test
    fun `given empty list when creating round robin then it fails`() {
        val list = emptyList<Int>()

        assertFailsWith<IllegalArgumentException> { list.toRoundRobin() }
    }

    @Test
    fun `given sequence when iterating round robin then elements cycle infinitely`() {
        val sequence = sequenceOf(1, 2)

        val taken = sequence.toRoundRobin().take(5).toList()

        assertEquals(listOf(1, 2, 1, 2, 1), taken)
    }

    @Test
    fun `given list when moving elements within bounds then they are relocated`() {
        val list = listOf(1, 2, 3)

        val result = listOf(list.move(0, 2), list.move(2, 0), list.move(0, 10))

        assertEquals(listOf(listOf(2, 3, 1), listOf(3, 1, 2), listOf(2, 3, 1)), result)
    }

    @Test
    fun `given list when moving to same index or from invalid index then same list is returned`() {
        val list = listOf(1, 2, 3)

        val result = listOf(list.move(1, 1), list.move(5, 0), list.move(-1, 0))

        result.forEach { assertSame(list, it) }
    }

    @Test
    fun `given list when removing valid index then element is dropped`() {
        val list = listOf(1, 2, 3)

        val result = list.remove(1)

        assertEquals(listOf(1, 3), result)
    }

    @Test
    fun `given list when removing invalid index then same list is returned`() {
        val list = listOf(1, 2, 3)

        val result = list.remove(3)

        assertSame(list, result)
    }

    @Test
    fun `given list when replacing valid index then element is mapped`() {
        val list = listOf(1, 2, 3)

        val result = list.replace(1) { it * 10 }

        assertEquals(listOf(1, 20, 3), result)
    }

    @Test
    fun `given list when replacing invalid index then same list is returned`() {
        val list = listOf(1, 2, 3)

        val result = list.replace(-1) { it * 10 }

        assertSame(list, result)
    }

    @Test
    fun `given lazy sequence when prefetching then first elements are consumed eagerly`() {
        val consumed = mutableListOf<Int>()
        val source = sequence {
            for (i in 1..5) {
                consumed += i
                yield(i)
            }
        }

        val prefetched = source.prefetch(2)

        assertEquals(listOf(1, 2), consumed)
        assertEquals(listOf(1, 2, 3, 4, 5), prefetched.toList())
    }

    @Test
    fun `given prefetched sequence iterated once when iterating again then it fails`() {
        val prefetched = sequenceOf(1, 2, 3).prefetch(1)
        val _ = prefetched.toList()

        assertFailsWith<IllegalStateException> { prefetched.toList() }
    }

    @Test
    fun `given sequence shorter than prefetch size when prefetching then all elements are kept`() {
        val sequence = sequenceOf(1)

        val prefetched = sequence.prefetch(3)

        assertEquals(listOf(1), prefetched.toList())
    }
}
