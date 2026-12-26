package com.vsevolodganin.clicktrack.share

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class OpenedClickTrack(val id: ClickTrackId.Opened, val value: ClickTrack)

@SingleIn(ApplicationScope::class)
@Inject
class OpenedClickTracks {
    private val _items = MutableStateFlow<List<OpenedClickTrack>>(emptyList())
    val items: StateFlow<List<OpenedClickTrack>> = _items

    private var nextId = 0L

    fun open(clickTracks: List<ClickTrack>) {
        _items.value = clickTracks.map { OpenedClickTrack(ClickTrackId.Opened(nextId++), it) }
    }

    fun close() {
        _items.value = emptyList()
    }
}
