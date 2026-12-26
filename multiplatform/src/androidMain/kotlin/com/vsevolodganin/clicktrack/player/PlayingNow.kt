package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@SingleIn(ApplicationScope::class)
@Inject
class PlayingNow {
    private val _item = MutableStateFlow<PlayingNowItem?>(null)
    val item: StateFlow<PlayingNowItem?> = _item

    fun set(item: PlayingNowItem?) {
        _item.value = item
    }
}
