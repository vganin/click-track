package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import kotlinx.coroutines.flow.StateFlow

interface SoundLibraryViewModel {
    val state: StateFlow<SoundLibraryState?>
    val selectionIds: StateFlow<Set<ClickSoundsId.Database>>
    val removedIds: StateFlow<List<ClickSoundsId.Database>>

    fun onBackClick()

    fun onAddNewClick()

    fun onItemClick(id: ClickSoundsId)

    fun onItemRemove(id: ClickSoundsId.Database)

    fun onItemSelectionToggle(id: ClickSoundsId.Database)

    fun onSelectionToggleAll()

    fun onSelectionClose()

    fun onSelectionRemove()

    fun onUndoRemove()

    fun onRemovedMessageDismiss()

    fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType)

    fun onItemSoundTestToggle(id: ClickSoundsId)
}
