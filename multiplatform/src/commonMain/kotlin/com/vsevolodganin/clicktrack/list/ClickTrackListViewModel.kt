package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.StateFlow

interface ClickTrackListViewModel {
    val state: StateFlow<ClickTrackListState>
    val dock: StateFlow<DockState?>
    val removedName: StateFlow<String?>

    fun onAddClick()

    fun onTrainingClick()

    fun onItemClick(id: ClickTrackId.Database)

    fun onItemTogglePlay(id: ClickTrackId.Database)

    fun onItemRemove(id: ClickTrackId.Database)

    fun onUndoRemove()

    fun onRemovedMessageDismiss()

    fun onDockClick()

    fun onDockTogglePlay()

    fun onDockStop()

    fun onMenuClick()

    fun onItemMove(from: Int, to: Int)

    fun onItemMoveFinished()
}
