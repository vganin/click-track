package com.vsevolodganin.clicktrack.model

import kotlin.time.Duration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.contentOrNull

@Serializable
sealed interface CueDuration {
    enum class Type {
        BEATS,
        MEASURES,
        TIME,
    }

    val type: Type

    @Serializable
    @SerialName("beats")
    data class Beats(val value: Int) : CueDuration {
        init {
            require(value >= 0) { "Beats count should be non-negative but was: $value" }
        }

        override val type: Type
            get() = Type.BEATS
    }

    @Serializable
    @SerialName("measures")
    data class Measures(val value: Int) : CueDuration {
        init {
            require(value >= 0) { "Measures count should be non-negative but was: $value" }
        }

        override val type: Type
            get() = Type.MEASURES
    }

    @Serializable
    @SerialName("time")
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

object CueDurationWithOldNamesSerializer : JsonTransformingSerializer<CueDuration>(CueDuration.serializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement {
        val type = ((element as? JsonObject)?.get("type") as? JsonPrimitive)?.contentOrNull ?: return element
        if (!type.startsWith(OLD_TYPE_PREFIX)) return element
        return JsonObject(element + ("type" to JsonPrimitive(type.removePrefix(OLD_TYPE_PREFIX).lowercase())))
    }

    private const val OLD_TYPE_PREFIX = "com.vsevolodganin.clicktrack.lib.CueDuration."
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
