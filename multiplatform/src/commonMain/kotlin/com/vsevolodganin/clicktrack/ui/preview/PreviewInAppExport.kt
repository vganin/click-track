package com.vsevolodganin.clicktrack.ui.preview

import com.vsevolodganin.clicktrack.export.ExportMessage
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

object PreviewInAppExport : InAppExport {
    override val states: StateFlow<Map<ClickTrackId.Database, ExportState>> = MutableStateFlow(emptyMap())
    override val openedSheet: StateFlow<ClickTrackId.Database?> = MutableStateFlow(null)
    override val messages: Flow<ExportMessage> = emptyFlow()

    override fun start(id: ClickTrackId.Database) = Unit

    override fun cancel(id: ClickTrackId.Database) = Unit

    override fun openSheet(id: ClickTrackId.Database) = Unit

    override fun closeSheet() = Unit

    override fun toggleListening(id: ClickTrackId.Database) = Unit

    override fun showInFiles() = Unit

    override fun share(id: ClickTrackId.Database) = Unit
}
