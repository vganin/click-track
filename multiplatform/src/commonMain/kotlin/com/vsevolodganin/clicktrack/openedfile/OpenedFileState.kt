package com.vsevolodganin.clicktrack.openedfile

import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress

data class OpenedFileState(val items: List<Item>) {
    val isSelectable: Boolean get() = items.size > 1
    val selectedCount: Int get() = items.count { it.isSelected }

    data class Item(
        val id: ClickTrackId.Opened,
        val clickTrack: ClickTrack,
        val progress: PlayProgress?,
        val isSelected: Boolean = true,
        val isDuplicate: Boolean = false,
    )
}
