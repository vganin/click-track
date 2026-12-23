package com.vsevolodganin.clicktrack.ui.piece

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberInputFormatTest {

    @Test
    fun `given count with non digits when sanitizing then only digits are kept`() {
        val text = "-1.2,0 "

        val sanitized = NumberInputFormat.COUNT.sanitize(text, previousText = "")

        assertEquals("120", sanitized)
    }

    @Test
    fun `given too many digits in count when sanitizing then text is cut to three digits`() {
        val text = "123456"

        val sanitized = NumberInputFormat.COUNT.sanitize(text, previousText = "")

        assertEquals("123", sanitized)
    }

    @Test
    fun `given count when parsing then it is the number`() {
        val text = "132"

        val number = NumberInputFormat.COUNT.parse(text)

        assertEquals(132, number)
    }

    @Test
    fun `given empty text when parsing then there is no number in any format`() {
        val formats = NumberInputFormat.entries

        val numbers = formats.map { it.parse(it.sanitize("", previousText = "")) }

        assertEquals(formats.map { null }, numbers)
    }

    @Test
    fun `given digits when sanitizing clock then they fill it from the right`() {
        val typed = listOf("1", "0:013", "0:130", "1:305", "13:050", "1:30:500", "10:00:000")

        val sanitized = typed.map { NumberInputFormat.CLOCK.sanitize(it, previousText = "") }

        assertEquals(listOf("0:01", "0:13", "1:30", "13:05", "1:30:50", "13:05:00", "10:00:00"), sanitized)
    }

    @Test
    fun `given clock with last digit deleted when sanitizing then other digits move right`() {
        val text = "1:3"

        val sanitized = NumberInputFormat.CLOCK.sanitize(text, previousText = "1:30")

        assertEquals("0:13", sanitized)
    }

    @Test
    fun `given clock with only zeros when sanitizing then it is empty`() {
        val text = "0:0"

        val sanitized = NumberInputFormat.CLOCK.sanitize(text, previousText = "0:01")

        assertEquals("", sanitized)
    }

    @Test
    fun `given clock when parsing then it is the number of seconds`() {
        val texts = listOf("0:05", "1:30", "1:90", "1:02:03", "10:00:00")

        val numbers = texts.map(NumberInputFormat.CLOCK::parse)

        assertEquals(listOf(5, 90, 150, 3723, 36_000), numbers)
    }

    @Test
    fun `given negative number replaced with digits when sanitizing then sign is kept`() {
        val text = "7"

        val sanitized = NumberInputFormat.SIGNED.sanitize(text, previousText = "−12")

        assertEquals("−7", sanitized)
    }

    @Test
    fun `given positive number when minus is typed then number becomes negative`() {
        val text = "+12-"

        val sanitized = NumberInputFormat.SIGNED.sanitize(text, previousText = "+12")

        assertEquals("−12", sanitized)
    }

    @Test
    fun `given zero offset when sanitizing then it is positive`() {
        val text = "±0"

        val sanitized = NumberInputFormat.SIGNED.sanitize(text, previousText = text)

        assertEquals("+0", sanitized)
    }

    @Test
    fun `given signed numbers when parsing then sign is applied`() {
        val texts = listOf("−12", "+12", "+0")

        val numbers = texts.map(NumberInputFormat.SIGNED::parse)

        assertEquals(listOf(-12, 12, 0), numbers)
    }

    @Test
    fun `given sign without digits when parsing then there is no number`() {
        val text = "−"

        val number = NumberInputFormat.SIGNED.parse(text)

        assertNull(number)
    }

    @Test
    fun `given signed number when flipping sign twice then it is the same`() {
        val text = "+12"

        val flipped = withFlippedSign(text)

        assertEquals("−12", flipped)
        assertEquals(text, withFlippedSign(flipped))
    }
}
