package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface CueDuration {
    enum class Type {
        BEATS,
        MEASURES,
        TIME,
    }

    val type: Type

    @Serializable
    @SerialName("com.vsevolodganin.clicktrack.lib.CueDuration.Beats") // For backward compatibility
    data class Beats(val value: Int) : CueDuration {
        init {
            require(value >= 0) { "Beats count should be non-negative but was: $value" }
        }

        override val type: Type
            get() = Type.BEATS
    }

    @Serializable
    @SerialName("com.vsevolodganin.clicktrack.lib.CueDuration.Measures") // For backward compatibility
    data class Measures(val value: Int) : CueDuration {
        init {
            require(value >= 0) { "Measures count should be non-negative but was: $value" }
        }

        override val type: Type
            get() = Type.MEASURES
    }

    @Serializable
    @SerialName("com.vsevolodganin.clicktrack.lib.CueDuration.Time") // For backward compatibility
    data class Time(
        @Suppress("DEPRECATION") // Kept legacy serializer for backward compatibility
        @Serializable(com.vsevolodganin.clicktrack.utils.time.LegacyDurationSerializer::class)
        val value: Duration,
    ) : CueDuration {
        init {
            require(value >= Duration.ZERO) { "Time should be non-negative but was: $value" }
        }

        override val type: Type
            get() = Type.TIME
    }
}

fun CueDuration.asTimeGiven(tempo: BeatsPerMinute, timeSignature: TimeSignature): Duration =
    asTimeGiven(tempo.interval, timeSignature)

fun CueDuration.asTimeGiven(beatInterval: Duration, timeSignature: TimeSignature): Duration {
    return when (this) {
        is CueDuration.Time -> value
        is CueDuration.Beats -> beatInterval * value
        is CueDuration.Measures -> beatInterval * timeSignature.noteCount * value
    }
}
