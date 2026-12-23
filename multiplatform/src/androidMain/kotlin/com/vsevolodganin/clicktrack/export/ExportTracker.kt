package com.vsevolodganin.clicktrack.export

import android.net.Uri
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.util.UUID
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

@SingleIn(ApplicationScope::class)
@Inject
class ExportTracker {
    private val runningWork = mutableMapOf<ClickTrackId.Database, UUID>()
    private val files = mutableMapOf<ClickTrackId.Database, Uri>()
    private val messageChannel = Channel<ExportMessage>(Channel.CONFLATED)

    val states = MutableStateFlow<Map<ClickTrackId.Database, ExportState>>(emptyMap())
    val openedSheet = MutableStateFlow<ClickTrackId.Database?>(null)
    val messages = messageChannel.receiveAsFlow()

    @Volatile
    var isAppVisible = false

    @Synchronized
    fun start(id: ClickTrackId.Database, workId: UUID, clickTrack: ClickTrack) {
        runningWork[id] = workId
        files -= id
        states.update { it + (id to ExportState.InProgress(clickTrack, progress = 0f)) }
    }

    @Synchronized
    fun updateProgress(id: ClickTrackId.Database, workId: UUID, progress: Float) {
        if (runningWork[id] != workId) return
        states.update { states ->
            val state = states[id] as? ExportState.InProgress ?: return@update states
            states + (id to state.copy(progress = progress))
        }
    }

    @Synchronized
    fun finish(id: ClickTrackId.Database, workId: UUID, result: ExportState, file: Uri?): Boolean {
        if (runningWork[id] != workId) return false
        runningWork -= id
        if (file != null) files[id] = file
        states.update { it + (id to result) }
        if (!isAppVisible) return false
        announce(id, result)
        return true
    }

    @Synchronized
    fun stop(id: ClickTrackId.Database, workId: UUID) {
        if (runningWork[id] == workId) forget(id)
    }

    @Synchronized
    fun forget(id: ClickTrackId.Database) {
        runningWork -= id
        files -= id
        states.update { it - id }
        openedSheet.compareAndSet(id, null)
    }

    @Synchronized
    fun forgetResult(id: ClickTrackId.Database) {
        if (id in runningWork) return
        files -= id
        states.update { it - id }
    }

    @Synchronized
    fun file(id: ClickTrackId.Database): Uri? = files[id]

    @Synchronized
    fun reportMissing(id: ClickTrackId.Database, file: Uri) {
        if (files[id] != file) return
        files -= id
        val clickTrack = states.value[id]?.clickTrack ?: return
        val state = ExportState.Missing(clickTrack)
        states.update { it + (id to state) }
        announce(id, state)
    }

    fun reportFolderNotOpened(path: String) {
        messageChannel.trySend(ExportMessage.FolderNotOpened(path))
    }

    private fun announce(id: ClickTrackId.Database, state: ExportState) {
        if (openedSheet.value != id) messageChannel.trySend(ExportMessage.Result(id, state))
    }
}
