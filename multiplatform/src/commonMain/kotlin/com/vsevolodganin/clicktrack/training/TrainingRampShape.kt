package com.vsevolodganin.clicktrack.training

import kotlinx.serialization.Serializable

@Serializable
enum class TrainingRampShape {
    LINEAR,
    PYRAMID,
    SAWTOOTH,
}
