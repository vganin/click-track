package com.vsevolodganin.clicktrack.edit

import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.convertedTo

class CueLengthConverter {
    private data class Conversion(
        val source: CueDuration,
        val result: CueDuration,
        val tempo: BeatsPerMinute,
        val timeSignature: TimeSignature,
    )

    private val lastConversions = mutableMapOf<String, Conversion>()

    fun convert(
        cueId: String,
        duration: CueDuration,
        type: CueDuration.Type,
        tempo: BeatsPerMinute,
        timeSignature: TimeSignature,
    ): CueDuration {
        val source = lastConversions[cueId]
            ?.takeIf { it.result == duration && it.tempo == tempo && it.timeSignature == timeSignature }
            ?.source
            ?: duration
        val result = source.convertedTo(type, tempo, timeSignature)
        lastConversions[cueId] = Conversion(source, result, tempo, timeSignature)
        return result
    }
}
