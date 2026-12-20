package com.vsevolodganin.clicktrack.metronome

enum class TempoStep(val value: Int) {
    ONE(1),
    TWO(2),
    FIVE(5),
    ;

    companion object {
        fun fromValue(value: Int): TempoStep = entries.firstOrNull { it.value == value } ?: ONE
    }
}
