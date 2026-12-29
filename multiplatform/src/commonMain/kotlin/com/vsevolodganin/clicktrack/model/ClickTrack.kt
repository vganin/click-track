package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ClickTrack(
    val name: String,
    val cues: List<Cue>,
    val loop: Boolean,
    @JsonNames("tempoDiff")
    val tempoOffset: BeatsPerMinuteOffset = BeatsPerMinuteOffset.ZERO,
    val section: CueSection? = null,
) {
    val durationInTime: Duration by lazy {
        cues.map { it.durationAsTimeWithBpmOffset(tempoOffset) }
            .reduceOrNull { acc, duration -> acc + duration }
            ?: Duration.ZERO
    }
}
