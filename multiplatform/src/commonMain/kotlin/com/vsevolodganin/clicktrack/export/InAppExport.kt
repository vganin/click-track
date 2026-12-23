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
        val fileSize: String,
        val isListening: Boolean,
        val fileName: String? = null,
    ) : ExportState

    data class Missing(override val clickTrack: ClickTrack) : ExportState

    data class Failed(override val clickTrack: ClickTrack, val reason: ExportFailureReason) : ExportState
}

sealed interface ExportMessage {
    data class Result(val id: ClickTrackId.Database, val state: ExportState) : ExportMessage

    data class FolderNotOpened(val path: String) : ExportMessage
}
