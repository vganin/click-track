package com.vsevolodganin.clicktrack.list

import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrackId
import kotlinx.coroutines.flow.StateFlow

interface ClickTrackListViewModel {
    val state: StateFlow<ClickTrackListState>

    fun onAddClick()

    fun onItemClick(id: ClickTrackId.Database)

    fun onItemTogglePlay(id: ClickTrackId.Database)

    fun onItemEdit(id: ClickTrackId.Database)

    fun onItemDuplicate(id: ClickTrackId.Database)

    fun onItemExport(id: ClickTrackId.Database)

    fun onItemExportCancel(id: ClickTrackId.Database)

    fun onItemRemove(id: ClickTrackId.Database)

    fun onItemRemoveUndo()

    fun onMenuClick()

    fun onItemMove(from: Int, to: Int)

    fun onItemMoveFinished()

    fun onMetronomeClick()

    fun onMetronomeTogglePlay()

    fun onMetronomeBpmChange(bpmDiff: BeatsPerMinuteOffset)

    fun onMetronomeExpandedChange(isExpanded: Boolean)

    fun onMetronomeHide()

    fun onMetronomeHideUndo()

    fun onMetronomeShow()

    fun onNowPlayingClick()

    fun onNowPlayingTogglePause()

    fun onNowPlayingStop()
}
