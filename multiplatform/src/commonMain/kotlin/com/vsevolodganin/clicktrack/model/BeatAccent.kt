package com.vsevolodganin.clicktrack.model

import kotlinx.serialization.Serializable

@Serializable
enum class BeatAccent {
    STRONG,
    WEAK,
    MUTED,
    ;

    fun next(): BeatAccent = entries[(ordinal + 1) % entries.size]
}

fun defaultBeatAccent(beatIndex: Int): BeatAccent = if (beatIndex == 0) BeatAccent.STRONG else BeatAccent.WEAK

fun List<BeatAccent>.fittedTo(beatCount: Int): List<BeatAccent> = List(beatCount.coerceAtLeast(0)) {
    getOrNull(it) ?: defaultBeatAccent(it)
}
