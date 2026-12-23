package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface InAppExport {
    val states: StateFlow<Map<ClickTrackId.Database, ExportState>>
    val openedSheet: StateFlow<ClickTrackId.Database?>
    val messages: Flow<ExportMessage>

    fun start(id: ClickTrackId.Database)

    fun cancel(id: ClickTrackId.Database)

    fun restore(id: ClickTrackId.Database, fileName: String)

    fun openSheet(id: ClickTrackId.Database)

    fun closeSheet()

    fun toggleListening(id: ClickTrackId.Database)

    fun showInFiles()

    fun share(id: ClickTrackId.Database)
}

sealed interface ExportState {
    val clickTrack: ClickTrack

    data class InProgress(override val clickTrack: ClickTrack, val progress: Float) : ExportState

    data class Finished(
        override val clickTrack: ClickTrack,
        val fileName: String,
        val fileSize: String,
        val isListening: Boolean,
    ) : ExportState

    data class Missing(override val clickTrack: ClickTrack) : ExportState

    data class Failed(override val clickTrack: ClickTrack, val reason: ExportFailureReason) : ExportState
}

data class ExportMessage(val id: ClickTrackId.Database, val state: ExportState)
