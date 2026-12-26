package com.vsevolodganin.clicktrack.wear.ui

import kotlin.math.sign

class RotarySteps(private val isLowResolution: Boolean, private val pixelsPerStep: Float) {
    private var remainder = 0f

    fun add(pixels: Float): Int {
        if (isLowResolution) return pixels.sign.toInt()
        if (pixels.sign != remainder.sign) remainder = 0f
        remainder += pixels
        val steps = (remainder / pixelsPerStep).toInt()
        remainder -= steps * pixelsPerStep
        return steps
    }
}
