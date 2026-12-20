package com.vsevolodganin.clicktrack.calibration

import kotlin.time.Duration
import kotlinx.serialization.Serializable

@Serializable
data class AudioOffsetCalibrationState(
    val isPlaying: Boolean,
    val tapCount: Int,
    val requiredTapCount: Int,
    val savedOffset: Duration,
    val measuredOffset: Duration?,
) {
    val isComplete: Boolean get() = tapCount >= requiredTapCount
}
