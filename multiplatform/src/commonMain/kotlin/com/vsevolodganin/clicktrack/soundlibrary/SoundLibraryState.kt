package com.vsevolodganin.clicktrack.soundlibrary

import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import kotlinx.serialization.Serializable

@Serializable
data class SoundLibraryState(
    val items: List<SelectableClickSoundsItem>,
)

@Serializable
sealed interface SelectableClickSoundsItem {
    val id: ClickSoundsId
    val isPlaying: Boolean
    val selected: Boolean

    @Serializable
    data class Builtin(
        val data: BuiltinClickSounds,
        override val isPlaying: Boolean,
        override val selected: Boolean,
    ) : SelectableClickSoundsItem {
        override val id: ClickSoundsId get() = ClickSoundsId.Builtin(data)
    }

    @Serializable
    data class UserDefined(
        override val id: ClickSoundsId.Database,
        val strongBeat: SoundFile?,
        val weakBeat: SoundFile?,
        override val isPlaying: Boolean,
        override val selected: Boolean,
    ) : SelectableClickSoundsItem {
        val canPlay: Boolean get() = listOfNotNull(strongBeat, weakBeat).any { !it.hasError }
        val hasError: Boolean get() = listOfNotNull(strongBeat, weakBeat).any { it.hasError }
    }
}

@Serializable
data class SoundFile(
    val name: String?,
    val hasError: Boolean,
)
