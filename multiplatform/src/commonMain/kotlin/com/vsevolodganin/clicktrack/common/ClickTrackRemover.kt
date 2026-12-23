package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.storage.ClickTrackRepository
import com.vsevolodganin.clicktrack.storage.RemovedClickTrack
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.getAndUpdate

@SingleIn(ApplicationScope::class)
@Inject
class ClickTrackRemover(
    private val clickTrackRepository: ClickTrackRepository,
) {
    private val _lastRemoved = MutableStateFlow<List<RemovedClickTrack>>(emptyList())

    val lastRemoved: StateFlow<List<RemovedClickTrack>> = _lastRemoved

    fun remove(ids: Collection<ClickTrackId.Database>) {
        val removed = clickTrackRepository.remove(ids)
        if (removed.isNotEmpty()) _lastRemoved.value = removed
    }

    fun undo() {
        clickTrackRepository.restore(_lastRemoved.getAndUpdate { emptyList() })
    }

    fun forget() {
        _lastRemoved.value = emptyList()
    }
}
