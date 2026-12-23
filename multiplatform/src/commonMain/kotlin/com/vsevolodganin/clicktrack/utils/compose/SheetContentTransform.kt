package com.vsevolodganin.clicktrack.utils.compose

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

fun sheetContentTransform(): ContentTransform {
    val isMotionReduced = isReducedMotionEnabled()
    return ContentTransform(
        targetContentEnter = fadeIn(tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS)),
        initialContentExit = fadeOut(tween(FADE_OUT_MILLIS)),
        sizeTransform = SizeTransform { _, _ -> if (isMotionReduced) snap() else tween(FADE_OUT_MILLIS + FADE_IN_MILLIS) },
    )
}

private const val FADE_OUT_MILLIS = 90
private const val FADE_IN_MILLIS = 210
