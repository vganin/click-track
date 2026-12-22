package com.vsevolodganin.clicktrack.model

import kotlin.math.floor
import kotlin.time.Duration

fun ClickTrack.cueIndexNear(position: Duration, minTouchDuration: Duration): Int {
    var start = Duration.ZERO
    val shortCue = cues.mapIndexedNotNull { index, cue ->
        val duration = cue.durationAsTimeWithBpmOffset(tempoOffset)
        val distance = (position - (start + duration / 2)).absoluteValue
        start += duration
        (index to distance).takeIf { duration < minTouchDuration && distance <= minTouchDuration / 2 }
    }.minByOrNull { (_, distance) -> distance }

    return shortCue?.first ?: cueAt(position)?.index ?: 0
}

fun ClickTrack.cueStartNear(position: Duration, maxDistance: Duration): Int? {
    val cue = cueAt(position) ?: return null
    val reach = minOf(maxDistance, cue.duration * MAX_SNAP_FRACTION)
    return when {
        cue.elapsed <= reach -> cue.index
        cue.index < cues.lastIndex && cue.duration - cue.elapsed <= reach -> cue.index + 1
        else -> null
    }
}

class BarSelector(private val barCount: Int, turnFraction: Double) {
    private val barsPerTurn = minOf(barCount, MAX_BARS_PER_TURN)
    private var position = turnFraction * barCount

    val bar: Int get() = floor(position).toInt().coerceIn(0, barCount - 1)

    fun turnBy(degrees: Float) {
        val overshoot = barsPerTurn / 2.0
        position = (position + degrees / 360.0 * barsPerTurn).coerceIn(-overshoot, barCount + overshoot)
    }
}

private const val MAX_SNAP_FRACTION = 0.25
private const val MAX_BARS_PER_TURN = 48
