package com.vsevolodganin.clicktrack.utils

import clicktrack.multiplatform.generated.resources.Res
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class GeneralExtensionsTest {
    @Test
    fun `given string when optionally casting to string then value is returned`() {
        val value: Any = "text"

        val result = value.optionalCast<String>()

        assertEquals("text", result)
    }

    @Test
    fun `given string when optionally casting to int then null is returned`() {
        val value: Any = "text"

        val result = value.optionalCast<Int>()

        assertNull(result)
    }

    @Test
    fun `given string when casting to string then value is returned`() {
        val value: Any = "text"

        val result = value.cast<String>()

        assertEquals("text", result)
    }

    @Test
    fun `given string when casting to int then it fails`() {
        val value: Any = "text"

        assertFailsWith<ClassCastException> { value.cast<Int>() }
    }

    @Test
    fun `given true condition when grabbing then value is produced`() {
        val condition = true

        val result = grabIf(condition) { 1 }

        assertEquals(1, result)
    }

    @Test
    fun `given false condition when grabbing then null is returned`() {
        val condition = false

        val result = grabIf(condition) { 1 }

        assertNull(result)
    }

    @Test
    fun `given multiplatform res alias when reading strings then generated strings are returned`() {
        val res = MultiplatformRes

        val strings = res.string

        assertEquals(Res.string, strings)
    }
}
