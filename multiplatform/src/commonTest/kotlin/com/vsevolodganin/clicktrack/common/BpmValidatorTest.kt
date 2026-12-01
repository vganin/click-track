package com.vsevolodganin.clicktrack.common

import com.vsevolodganin.clicktrack.model.bpm
import kotlin.test.Test
import kotlin.test.assertEquals

class BpmValidatorTest {
    private val validator = BpmValidator()

    @Test
    fun `given value in range when validating then it passes unchanged`() {
        val value = 120

        val result = validator.validate(value)

        assertEquals(false to 120.bpm, result.hasError to result.coercedBpm)
    }

    @Test
    fun `given value below range when validating then error is reported and value is coerced`() {
        val value = 0

        val result = validator.validate(value)

        assertEquals(true to 1.bpm, result.hasError to result.coercedBpm)
    }

    @Test
    fun `given value above range when validating then error is reported and value is coerced`() {
        val value = 1500

        val result = validator.validate(value)

        assertEquals(true to 999.bpm, result.hasError to result.coercedBpm)
    }
}
