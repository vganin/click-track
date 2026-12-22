package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.builtins.serializer

class ItemSelectionTest {
    private val componentContext = TestComponentContext()

    private fun selection(context: TestComponentContext = componentContext) = ItemSelection(context.context, String.serializer())

    @Test
    fun `given selected item when toggling items then they are added and removed`() {
        val selection = selection().apply { toggle("a") }

        selection.toggle("b")
        selection.toggle("a")

        assertEquals(setOf("b"), selection.selected.value)
    }

    @Test
    fun `given part of items selected when toggling all twice then all and then none are selected`() {
        val selection = selection().apply { toggle("a") }

        val results = List(2) {
            selection.toggleAll(listOf("a", "b"))
            selection.selected.value
        }

        assertEquals(listOf(setOf("a", "b"), emptySet()), results)
    }

    @Test
    fun `given selected items when some of them disappear then only the rest stays selected`() {
        val selection = selection().apply { toggleAll(listOf("a", "b")) }

        selection.retain(listOf("b", "c"))

        assertEquals(setOf("b"), selection.selected.value)
    }

    @Test
    fun `given selected item when going back then selection is cleared and the next back is not handled`() {
        val selection = selection().apply { toggle("a") }

        val handled = List(2) { componentContext.backDispatcher.back() }

        assertEquals(emptySet(), selection.selected.value)
        assertEquals(listOf(true, false), handled)
    }

    @Test
    fun `given selected item when recreating then it stays selected`() {
        selection().toggle("a")

        val recreated = selection(componentContext.recreate())

        assertEquals(setOf("a"), recreated.selected.value)
    }
}
