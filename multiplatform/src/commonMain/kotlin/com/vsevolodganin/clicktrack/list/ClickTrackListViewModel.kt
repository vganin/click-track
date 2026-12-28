package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.StateFlow

interface ClickTrackListViewModel {
    val state: StateFlow<ClickTrackListState>
    val dock: StateFlow<DockState?>
    val message: StateFlow<ClickTrackListMessage?>
    val selectedIds: StateFlow<Set<ClickTrackId.Database>>
    val stackLeadId: StateFlow<ClickTrackId.Database?>

    fun onAddClick()

    fun onTrainingClick()

    fun onAddFromFileClick()

    fun onItemClick(id: ClickTrackId.Database)

    fun onItemTogglePlay(id: ClickTrackId.Database)

    fun onItemRemove(id: ClickTrackId.Database)

    fun onItemSelectionToggle(id: ClickTrackId.Database)

    fun onSelectionToggleAll()

    fun onSelectionClose()

    fun onSelectionShare()

    fun onSelectionRemove()

    fun onMessageUndo()

    fun onMessageDismiss()

    fun onDockClick()

    fun onDockTogglePlay()

    fun onDockStop()

    fun onMenuClick()

    fun onItemMoveStarted(id: ClickTrackId.Database)

    fun onItemMove(from: Int, to: Int)

    fun onItemMoveFinished()
}
