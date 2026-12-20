package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.UserClickSounds
import kotlinx.serialization.Serializable

@Serializable
data class SoundLibraryState(
    val builtinItems: List<BuiltinSoundsItem>,
    val userItems: List<UserSoundsItem>,
    val previewBpm: BeatsPerMinute,
    val previewTimeSignature: TimeSignature,
    val previewProgress: PlayProgress? = null,
    val editor: SoundEditorState? = null,
    val removedItem: RemovedSounds? = null,
) {
    val editedItem: UserSoundsItem? get() = editor?.let { editor -> userItems.firstOrNull { it.id == editor.id } }
}

@Serializable
data class BuiltinSoundsItem(
    val data: BuiltinClickSounds,
    val selected: Boolean,
    val isPlaying: Boolean = false,
) {
    val id: ClickSoundsId get() = ClickSoundsId.Builtin(data)
}

@Serializable
data class UserSoundsItem(
    val id: ClickSoundsId.Database,
    val name: String,
    val fallbackName: String?,
    val strongBeat: SoundSlot,
    val weakBeat: SoundSlot,
    val isWeakBeatSameAsStrong: Boolean,
    val selected: Boolean,
    val isPlaying: Boolean,
) {
    val hasError: Boolean get() = strongBeat.hasError || weakBeat.hasError

    val isEmpty: Boolean get() = strongBeat.fileName == null && weakBeat.fileName == null

    val canPreview: Boolean get() = !hasError && !isEmpty

    val firstBrokenSlot: ClickSoundType?
        get() = when {
            strongBeat.hasError -> ClickSoundType.STRONG
            weakBeat.hasError -> ClickSoundType.WEAK
            else -> null
        }

    fun slot(type: ClickSoundType): SoundSlot = when (type) {
        ClickSoundType.STRONG -> strongBeat
        ClickSoundType.WEAK -> weakBeat
    }
}

@Serializable
data class SoundSlot(
    val fileName: String?,
    val hasError: Boolean,
    val volume: Float,
    val pitch: Int,
    val waveform: List<Float>,
)

@Serializable
data class SoundEditorState(
    val id: ClickSoundsId.Database,
    val isNew: Boolean,
)

@Serializable
data class RemovedSounds(
    val sounds: UserClickSounds,
    val name: String?,
    val wasSelected: Boolean,
)
