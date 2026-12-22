package com.vsevolodganin.clicktrack.ui.piece

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

enum class NumberInputFormat(internal val widthSample: String) {
    COUNT(widthSample = "000") {
        override fun sanitize(text: String, previousText: String): String = text.digits(MAX_COUNT_DIGITS)

        override fun parse(text: String): Int? = text.toIntOrNull()
    },

    SIGNED(widthSample = "−000") {
        override fun sanitize(text: String, previousText: String): String {
            val isNegative = if (previousText.startsWith(MINUS)) '+' !in text else MINUS in text || '-' in text
            return (if (isNegative) MINUS else '+') + text.digits(MAX_COUNT_DIGITS)
        }

        override fun parse(text: String): Int? = text.drop(1).toIntOrNull()?.let { if (text.startsWith(MINUS)) -it else it }
    },

    CLOCK(widthSample = "00:00:00") {
        override fun sanitize(text: String, previousText: String): String {
            val digits = text.filter { it in '0'..'9' }.trimStart('0').take(MAX_CLOCK_DIGITS)
            if (digits.isEmpty()) return ""
            val groups = digits.padStart(MIN_CLOCK_DIGITS, '0').reversed().chunked(2)
            return groups.joinToString(":").reversed()
        }

        override fun parse(text: String): Int? {
            if (text.isEmpty()) return null
            val (seconds, minutes, hours) = text.split(':').map { it.toIntOrNull() ?: return null }.reversed() + listOf(0, 0)
            return (hours.hours + minutes.minutes + seconds.seconds).inWholeSeconds.toInt()
        }
    }, ;

    abstract fun sanitize(text: String, previousText: String): String

    abstract fun parse(text: String): Int?
}

fun withFlippedSign(text: String): String = if (text.startsWith(MINUS)) "+${text.drop(1)}" else "$MINUS${text.drop(1)}"

private fun String.digits(maxCount: Int) = filter { it in '0'..'9' }.take(maxCount)

private const val MINUS = '−'
private const val MAX_COUNT_DIGITS = 3
private const val MIN_CLOCK_DIGITS = 3
private const val MAX_CLOCK_DIGITS = 6
