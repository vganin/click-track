package com.vsevolodganin.clicktrack.feedback

import android.app.Activity
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(MainControllerScope::class)
@ContributesBinding(MainControllerScope::class)
@Inject
class BeatVibratorImpl(activity: Activity) : BeatVibrator {
    private val vibrator = ContextCompat.getSystemService(activity, Vibrator::class.java)

    override fun vibrate(isStrong: Boolean) {
        vibrator ?: return
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> vibrator.vibrate(
                beatEffect(isStrong),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA),
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                @Suppress("DEPRECATION")
                vibrator.vibrate(beatEffect(isStrong), audioAttributes)
            else ->
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isStrong) STRONG_MILLIS else WEAK_MILLIS, audioAttributes)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun beatEffect(isStrong: Boolean) =
        VibrationEffect.createPredefined(if (isStrong) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_TICK)

    private companion object {
        const val STRONG_MILLIS = 50L
        const val WEAK_MILLIS = 25L
        val audioAttributes: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
    }
}
