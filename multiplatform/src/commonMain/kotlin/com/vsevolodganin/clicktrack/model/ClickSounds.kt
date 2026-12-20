package com.vsevolodganin.clicktrack.model

import kotlinx.serialization.Serializable

@Serializable
data class ClickSounds(
    val strongBeat: ClickSoundSource?,
    val weakBeat: ClickSoundSource?,
    val name: String? = null,
) {
    val asIterable: Iterable<ClickSoundSource> get() = listOfNotNull(strongBeat, weakBeat)

    val isWeakBeatSameAsStrong: Boolean get() = strongBeat != null && weakBeat?.uri == strongBeat.uri

    fun beatByType(type: ClickSoundType) = when (type) {
        ClickSoundType.STRONG -> strongBeat
        ClickSoundType.WEAK -> weakBeat
    }

    fun withBeat(type: ClickSoundType, source: ClickSoundSource?) = when (type) {
        ClickSoundType.STRONG -> copy(strongBeat = source)
        ClickSoundType.WEAK -> copy(weakBeat = source)
    }
}
