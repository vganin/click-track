package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.export.ExportMessage
import com.vsevolodganin.clicktrack.export.ExportState
import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

class FakeInAppExport : InAppExport {
    val started = mutableListOf<ClickTrackId.Database>()
    val shared = mutableListOf<ClickTrackId.Database>()
    val messageChannel = Channel<ExportMessage>(Channel.UNLIMITED)

    override val states = MutableStateFlow<Map<ClickTrackId.Database, ExportState>>(emptyMap())
    override val openedSheet = MutableStateFlow<ClickTrackId.Database?>(null)
    override val messages = messageChannel.receiveAsFlow()

    override fun start(id: ClickTrackId.Database) {
        started += id
    }

    override fun cancel(id: ClickTrackId.Database) = Unit

    override fun openSheet(id: ClickTrackId.Database) {
        openedSheet.value = id
    }

    override fun closeSheet() {
        openedSheet.value = null
    }

    override fun toggleListening(id: ClickTrackId.Database) = Unit

    override fun showInFiles() = Unit

    override fun share(id: ClickTrackId.Database) {
        shared += id
    }
}
