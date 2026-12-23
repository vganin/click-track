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
    private val _lastRemoved = MutableStateFlow<RemovedClickTrack?>(null)

    val lastRemoved: StateFlow<RemovedClickTrack?> = _lastRemoved

    fun remove(id: ClickTrackId.Database) {
        val removed = clickTrackRepository.remove(id) ?: return
        _lastRemoved.value = removed
    }

    fun undo() {
        val removed = _lastRemoved.getAndUpdate { null } ?: return
        clickTrackRepository.restore(removed)
    }

    fun forget() {
        _lastRemoved.value = null
    }
}
