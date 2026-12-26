package com.vsevolodganin.clicktrack.wear

import android.app.Application
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

@SingleIn(ApplicationScope::class)
@Inject
class AudioOutputs(
    private val application: Application,
    private val audioManager: AudioManager,
) {
    val isAvailable: Flow<Boolean> = callbackFlow {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                trySend(hasOutput())
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                trySend(hasOutput())
            }
        }
        send(hasOutput())
        audioManager.registerAudioDeviceCallback(callback, Handler(application.mainLooper))
        awaitClose { audioManager.unregisterAudioDeviceCallback(callback) }
    }.distinctUntilChanged()

    private fun hasOutput(): Boolean = application.packageManager.hasSystemFeature(PackageManager.FEATURE_AUDIO_OUTPUT) &&
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in AUDIBLE_TYPES }

    private companion object {
        val AUDIBLE_TYPES = setOf(
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_HEARING_AID,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        )
    }
}
