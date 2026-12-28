package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class OpenedClickTrack(val id: ClickTrackId.Opened, val value: ClickTrack)

@SingleIn(ApplicationScope::class)
@Inject
class OpenedClickTracks {
    private val _items = MutableStateFlow<List<OpenedClickTrack>>(emptyList())
    val items: StateFlow<List<OpenedClickTrack>> = _items

    private val _deselected = MutableStateFlow<Set<ClickTrackId.Opened>>(emptySet())
    val deselected: StateFlow<Set<ClickTrackId.Opened>> = _deselected

    val selected: List<ClickTrack> get() = items.value.filter { it.id !in deselected.value }.map { it.value }

    var isFromOtherApp = false
        private set

    private var nextId = 0L

    fun open(clickTracks: List<ClickTrack>, isFromOtherApp: Boolean = false) {
        this.isFromOtherApp = isFromOtherApp
        _deselected.value = emptySet()
        _items.value = clickTracks.map { OpenedClickTrack(ClickTrackId.Opened(nextId++), it) }
    }

    fun toggleSelection(id: ClickTrackId.Opened) {
        if (_items.value.size > 1) _deselected.update { if (id in it) it - id else it + id }
    }

    fun toggleSelectionOfAll() {
        val ids = _items.value.map { it.id }.toSet()
        if (ids.size > 1) _deselected.update { if (it.isEmpty()) ids else emptySet() }
    }

    fun close() {
        _deselected.value = emptySet()
        _items.value = emptyList()
    }
}
