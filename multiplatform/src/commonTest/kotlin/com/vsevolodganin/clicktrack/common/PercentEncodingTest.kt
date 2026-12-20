package com.vsevolodganin.clicktrack.common

import kotlin.test.Test
import kotlin.test.assertEquals

class PercentEncodingTest {
    @Test
    fun `given unreserved characters when encoding then they are kept`() {
        val value = "Az09-._~"

        val encoded = percentEncoded(value)

        assertEquals("Az09-._~", encoded)
    }

    @Test
    fun `given query delimiters and whitespace when encoding then they are escaped`() {
        val value = "a b&c=d?\n"

        val encoded = percentEncoded(value)

        assertEquals("a%20b%26c%3Dd%3F%0A", encoded)
    }

    @Test
    fun `given non ascii text when encoding then utf8 bytes are escaped`() {
        val value = "Ж"

        val encoded = percentEncoded(value)

        assertEquals("%D0%96", encoded)
    }
}
