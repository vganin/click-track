package com.vsevolodganin.clicktrack.utils.compose

import kotlin.math.PI

const val FULL_ANGLE_DEGREES = 360f
const val HALF_ANGLE_DEGREES = 180f
const val RADIANS_TO_DEGREES = (HALF_ANGLE_DEGREES / PI).toFloat()

fun Float.toDegrees(): Float = this * RADIANS_TO_DEGREES

fun Float.toRadians(): Float = this / HALF_ANGLE_DEGREES * PI.toFloat()
