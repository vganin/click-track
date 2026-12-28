package com.vsevolodganin.clicktrack.feedback

import com.vsevolodganin.clicktrack.settings.allowsBeatEffects
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

data class BeatEffectsSettings(val flash: Boolean, val vibrate: Boolean) {
    val isAnyOn: Boolean get() = flash || vibrate
}

val UserPreferencesRepository.beatEffects: BeatEffectsSettings
    get() {
        val isAllowed = screenOnMode.value.allowsBeatEffects
        return BeatEffectsSettings(flash = isAllowed && flashOnBeat.value, vibrate = isAllowed && vibrateOnBeat.value)
    }

val UserPreferencesRepository.beatEffectsFlow: Flow<BeatEffectsSettings>
    get() = combine(screenOnMode.flow, flashOnBeat.flow, vibrateOnBeat.flow) { screenOnMode, flash, vibrate ->
        val isAllowed = screenOnMode.allowsBeatEffects
        BeatEffectsSettings(flash = isAllowed && flash, vibrate = isAllowed && vibrate)
    }.distinctUntilChanged()
