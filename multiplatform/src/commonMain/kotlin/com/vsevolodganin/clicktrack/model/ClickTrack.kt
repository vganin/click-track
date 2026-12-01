package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClickTrack(
    val name: String,
    val cues: List<Cue>,
    val loop: Boolean,
    // For backward compatibility
    @SerialName("tempoDiff")
    val tempoOffset: BeatsPerMinuteOffset = BeatsPerMinuteOffset.ZERO,
) {
    val durationInTime: Duration by lazy {
        cues.map { it.durationAsTimeWithBpmOffset(tempoOffset) }
            .reduceOrNull { acc, duration -> acc + duration }
            ?: Duration.ZERO
    }
}
