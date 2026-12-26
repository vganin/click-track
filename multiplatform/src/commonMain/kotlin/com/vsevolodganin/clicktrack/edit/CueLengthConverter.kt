package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.convertedTo
import kotlin.time.Duration

class CueLengthConverter {
    private data class Conversion(
        val source: CueDuration,
        val result: CueDuration,
        val beatInterval: Duration,
        val timeSignature: TimeSignature,
    )

    private val lastConversions = mutableMapOf<String, Conversion>()

    fun convert(
        cueId: String,
        duration: CueDuration,
        type: CueDuration.Type,
        beatInterval: Duration,
        timeSignature: TimeSignature,
    ): CueDuration {
        val source = lastConversions[cueId]
            ?.takeIf { it.result == duration && it.beatInterval == beatInterval && it.timeSignature == timeSignature }
            ?.source
            ?: duration
        val result = source.convertedTo(type, beatInterval, timeSignature)
        lastConversions[cueId] = Conversion(source, result, beatInterval, timeSignature)
        return result
    }
}
