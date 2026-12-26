package com.vsevolodganin.clicktrack.openedfile

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress

data class OpenedFileState(val items: List<Item>) {
    data class Item(
        val id: ClickTrackId.Opened,
        val clickTrack: ClickTrack,
        val progress: PlayProgress?,
    )
}
