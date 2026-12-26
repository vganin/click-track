package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class BeatVibratorImpl : BeatVibrator {
    private val strongGenerator by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy) }
    private val weakGenerator by lazy { UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight) }

    override fun vibrate(isStrong: Boolean) {
        dispatch_async(dispatch_get_main_queue()) {
            val generator = if (isStrong) strongGenerator else weakGenerator
            generator.impactOccurred()
            strongGenerator.prepare()
            weakGenerator.prepare()
        }
    }
}
