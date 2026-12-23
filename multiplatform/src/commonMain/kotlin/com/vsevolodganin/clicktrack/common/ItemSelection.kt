package com.vsevolodganin.clicktrack.common

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.backhandler.BackCallback
import com.vsevolodganin.clicktrack.utils.collection.immutable.move
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.SetSerializer

class ItemSelection<T : Any>(componentContext: ComponentContext, serializer: KSerializer<T>) {
    private val _selected = MutableStateFlow(
        componentContext.stateKeeper.consume(STATE_KEY, SetSerializer(serializer)).orEmpty(),
    )
    private val backCallback = BackCallback(isEnabled = _selected.value.isNotEmpty(), onBack = ::clear)

    private val _stackLead = MutableStateFlow<T?>(null)

    val selected: StateFlow<Set<T>> = _selected
    val stackLead: StateFlow<T?> = _stackLead

    init {
        componentContext.stateKeeper.register(STATE_KEY, SetSerializer(serializer)) { _selected.value }
        componentContext.backHandler.register(backCallback)
    }

    fun toggle(item: T) = select { if (item in it) it - item else it + item }

    fun toggleAll(items: Collection<T>) = select { if (it.containsAll(items)) emptySet() else items.toSet() }

    fun retain(items: Collection<T>) = select { it.intersect(items.toSet()) }

    fun clear() = select { emptySet() }

    fun startMove(item: T) {
        if (item in _selected.value && _selected.value.size > 1) _stackLead.value = item
    }

    fun finishMove() {
        _stackLead.value = null
    }

    fun <E> move(elements: List<E>, from: Int, to: Int, id: (E) -> T): List<E> {
        val lead = _stackLead.value ?: return elements.move(from, to)
        val (stack, others) = elements.partition { id(it) in _selected.value }
        val moved = elements.collapsed(lead, _selected.value, id).move(from, to)
        val stackIndex = moved.indexOfFirst { id(it) == lead }
        return others.take(stackIndex) + stack + others.drop(stackIndex)
    }

    private fun select(change: (Set<T>) -> Set<T>) {
        _selected.update(change)
        backCallback.isEnabled = _selected.value.isNotEmpty()
    }

    private companion object {
        const val STATE_KEY = "item_selection"
    }
}

fun <E, T : Any> List<E>.collapsed(stackLead: T?, selected: Set<T>, id: (E) -> T): List<E> {
    if (stackLead == null) return this
    return filter { id(it) == stackLead || id(it) !in selected }
}
