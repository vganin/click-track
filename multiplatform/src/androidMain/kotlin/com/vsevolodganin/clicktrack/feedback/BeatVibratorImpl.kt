package com.vsevolodganin.clicktrack.feedback

import android.app.Activity
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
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
        val millis = if (isStrong) STRONG_MILLIS else WEAK_MILLIS
        val amplitude = if (isStrong) STRONG_AMPLITUDE else WEAK_AMPLITUDE
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> vibrator.vibrate(
                VibrationEffect.createOneShot(millis, amplitude),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA),
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                @Suppress("DEPRECATION")
                vibrator.vibrate(VibrationEffect.createOneShot(millis, amplitude), audioAttributes)
            else ->
                @Suppress("DEPRECATION")
                vibrator.vibrate(millis, audioAttributes)
        }
    }

    private companion object {
        const val STRONG_MILLIS = 50L
        const val WEAK_MILLIS = 25L
        const val STRONG_AMPLITUDE = 255
        const val WEAK_AMPLITUDE = 130
        val audioAttributes: AudioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
    }
}
