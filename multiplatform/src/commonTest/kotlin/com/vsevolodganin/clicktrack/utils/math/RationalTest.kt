package com.vsevolodganin.clicktrack.utils.math

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json

class RationalTest {
    @Test
    fun `given reducible fraction when creating rational then it is normalized`() {
        val numerator = 2
        val denominator = 4

        val value = numerator over denominator

        assertEquals(1 to 2, value.numerator to value.denominator)
        assertEquals("1 over 2", value.toString())
    }

    @Test
    fun `given equivalent fractions when comparing equality then they are equal with same hash`() {
        val half = 1 over 2

        val equivalent = 2 over 4

        assertEquals(half, equivalent)
        assertEquals(half.hashCode(), equivalent.hashCode())
    }

    @Test
    fun `given rational when comparing with other values then only same fractions are equal`() {
        val value = 1 over 3

        val others = listOf<Any?>(null, "1 over 3", 2 over 3, 1 over 4)

        assertEquals(value, value)
        others.forEach { assertNotEquals(it, value) }
    }

    @Test
    fun `given int when converting to rational then denominator is one`() {
        val value = 5

        val rational = value.toRational()

        assertEquals(5 over 1, rational)
    }

    @Test
    fun `given zero constant when comparing with zero fraction then they are equal`() {
        val zero = Rational.ZERO

        val fraction = 0 over 7

        assertEquals(fraction, zero)
    }

    @Test
    fun `given rationals when comparing then order follows value`() {
        val third = 1 over 3
        val half = 1 over 2

        val result = listOf(third.compareTo(half), (2 over 3).compareTo(half), (2 over 4).compareTo(half))

        assertEquals(listOf(-1, 1, 0), result)
    }

    @Test
    fun `given rationals when taking minimum then smaller one is returned`() {
        val third = 1 over 3
        val half = 1 over 2

        val result = listOf(min(third, half), min(half, third))

        assertEquals(listOf(third, third), result)
    }

    @Test
    fun `given rationals when doing arithmetic then exact results are produced`() {
        val half = 1 over 2
        val third = 1 over 3

        val result = listOf(half + third, half - third, half * third)

        assertEquals(listOf(5 over 6, 1 over 6, 1 over 6), result)
    }

    @Test
    fun `given rational and int when multiplying and dividing then int results are produced`() {
        val value = 2 over 3

        val result = listOf(value * 6, 6 * value, value / 6, 6 / value)

        assertEquals(listOf(4, 4, 9, 9), result)
    }

    @Test
    fun `given rational and duration when multiplying and dividing then durations are produced`() {
        val value = 2 over 3

        val result = listOf(value * 6.seconds, 6.seconds * value, value / 6.seconds, 6.seconds / value)

        assertEquals(listOf(4.seconds, 4.seconds, 9.seconds, 9.seconds), result)
    }

    @Test
    fun `given rational when serializing and deserializing then it is preserved`() {
        val value = 3 over 9

        val decoded = Json.decodeFromString<Rational>(Json.encodeToString(value))

        assertEquals(value, decoded)
    }

    @Test
    fun `given ints when computing gcd and lcm then results are correct`() {
        val pairs = listOf(12 to 18, 5 to 0)

        val result = pairs.map { (lhs, rhs) -> gcd(lhs, rhs) } + lcm(12, 18)

        assertEquals(listOf(6, 5, 36), result)
    }

    @Test
    fun `given rationals when computing gcd and lcm then results are correct`() {
        val half = 1 over 2
        val third = 1 over 3

        val result = listOf(gcd(half, third), lcm(half, third), lcm(2 over 3, third))

        assertEquals(listOf(1 over 6, 1 over 1, 2 over 3), result)
    }
}
