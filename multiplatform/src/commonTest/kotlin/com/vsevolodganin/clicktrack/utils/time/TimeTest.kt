package com.vsevolodganin.clicktrack.utils.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class TimeTest {
    @Suppress("DEPRECATION")
    @Serializable
    private data class Holder(
        @Serializable(LegacyDurationSerializer::class)
        val value: Duration,
    )

    @Test
    fun `given durations when taking remainder then leftover is returned`() {
        val dividends = listOf(2500.milliseconds, 2.seconds)

        val remainders = dividends.map { it % 1.seconds }

        assertEquals(listOf(500.milliseconds, Duration.ZERO), remainders)
    }

    @Test
    fun `given legacy nanoseconds value when deserializing then duration is restored`() {
        val json = """{"value":1500000000.0}"""

        val holder = Json.decodeFromString<Holder>(json)

        assertEquals(Holder(1500.milliseconds), holder)
    }

    @Test
    fun `given duration when serializing with legacy serializer and back then it is preserved`() {
        val holder = Holder(1500.milliseconds)

        val decoded = Json.decodeFromString<Holder>(Json.encodeToString(holder))

        assertEquals(holder, decoded)
    }
}
