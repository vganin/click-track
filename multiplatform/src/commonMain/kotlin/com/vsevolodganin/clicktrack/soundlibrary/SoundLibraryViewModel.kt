package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import kotlinx.coroutines.flow.StateFlow

interface SoundLibraryViewModel {
    val state: StateFlow<SoundLibraryState?>

    fun onBackClick()

    fun onAddNewClick()

    fun onItemClick(id: ClickSoundsId)

    fun onItemPreviewToggle(id: ClickSoundsId)

    fun onItemEdit(id: ClickSoundsId.Database)

    fun onItemRemove(id: ClickSoundsId.Database)

    fun onUndoRemove()

    fun onRemovedMessageDismiss()

    fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType)

    fun onEditorDismiss()

    fun onNameChange(id: ClickSoundsId.Database, name: String)

    fun onSameSoundForWeakBeatChange(id: ClickSoundsId.Database, isSame: Boolean)

    fun onVolumeChange(id: ClickSoundsId.Database, type: ClickSoundType, volume: Float)

    fun onPitchChange(id: ClickSoundsId.Database, type: ClickSoundType, pitch: Int)
}
