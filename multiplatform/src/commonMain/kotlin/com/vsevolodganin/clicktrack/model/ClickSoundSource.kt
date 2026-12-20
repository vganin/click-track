package com.vsevolodganin.clicktrack.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ClickSoundSource(
    @JsonNames("value")
    val uri: String,
    val volume: Float = DEFAULT_VOLUME,
    val pitch: Int = DEFAULT_PITCH,
) {
    companion object {
        const val DEFAULT_VOLUME = 1f
        const val DEFAULT_PITCH = 0
        const val SAME_SOUND_WEAK_VOLUME = 0.6f
        val VOLUME_RANGE = 0f..1f
        val PITCH_RANGE = -12..12
    }
}
