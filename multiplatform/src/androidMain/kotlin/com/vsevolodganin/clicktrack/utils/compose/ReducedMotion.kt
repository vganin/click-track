package com.vsevolodganin.clicktrack.utils.compose

import android.animation.ValueAnimator
import android.os.Build

actual fun isReducedMotionEnabled(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()
