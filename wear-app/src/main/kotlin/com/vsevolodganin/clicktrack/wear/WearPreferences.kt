package com.vsevolodganin.clicktrack.wear

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@SingleIn(ApplicationScope::class)
@Inject
class WearPreferences(application: Application) {
    private val preferences = application.getSharedPreferences("wear_preferences", Context.MODE_PRIVATE)

    val isSoundOn = Toggle("sound")
    val isVibrationOn = Toggle("vibration")

    inner class Toggle(private val key: String) {
        private val state = MutableStateFlow(preferences.getBoolean(key, true))

        val flow: StateFlow<Boolean> = state

        fun set(value: Boolean) {
            state.value = value
            preferences.edit { putBoolean(key, value) }
        }
    }
}
