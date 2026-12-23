package com.vsevolodganin.clicktrack.utils.compose

import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

actual fun isReducedMotionEnabled(): Boolean = UIAccessibilityIsReduceMotionEnabled()
