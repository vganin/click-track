package com.vsevolodganin.clicktrack.wear

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.ambient.AmbientLifecycleObserver
import com.vsevolodganin.clicktrack.wear.ui.WearApp

class WearActivity : ComponentActivity() {

    private var isAmbient by mutableStateOf(false)

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        val mode = wearApplication.component.metronome.playing.value
        if (isGranted && mode != null) MetronomeService.start(this, mode)
    }

    private val ambientCallback = object : AmbientLifecycleObserver.AmbientLifecycleCallback {
        override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
            isAmbient = true
        }

        override fun onExitAmbient() {
            isAmbient = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(AmbientLifecycleObserver(this, ambientCallback))

        val metronome = wearApplication.component.metronome
        setContent {
            WearApp(
                metronome = metronome,
                editor = wearApplication.component.clickTrackEditor,
                training = wearApplication.component.training,
                isAmbient = isAmbient,
                onTogglePlay = { mode ->
                    val isStarting = metronome.playing.value != mode
                    metronome.togglePlay(mode)
                    if (isStarting) requestNotificationPermission()
                },
            )
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
