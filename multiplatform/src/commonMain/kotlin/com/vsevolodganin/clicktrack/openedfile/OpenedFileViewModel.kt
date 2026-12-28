package com.vsevolodganin.clicktrack.openedfile

import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.StateFlow

interface OpenedFileViewModel {
    val state: StateFlow<OpenedFileState>

    fun onBackClick()

    fun onItemTogglePlay(id: ClickTrackId.Opened)

    fun onItemToggleSelection(id: ClickTrackId.Opened)

    fun onToggleSelectionOfAll()

    fun onSaveClick()
}
