package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.PlayableId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@SingleIn(ApplicationScope::class)
@Inject
class PlayingNow {
    data class Item(val id: PlayableId, val isPaused: Boolean)

    private val _item = MutableStateFlow<Item?>(null)
    val item: StateFlow<Item?> = _item

    fun set(item: Item?) {
        _item.value = item
    }
}
