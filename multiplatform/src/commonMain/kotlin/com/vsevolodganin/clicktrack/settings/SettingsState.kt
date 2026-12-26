package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.theme.Theme

data class SettingsState(
    val theme: Theme,
    val language: AppLanguage,
    val ignoreAudioFocus: Boolean,
    val isIgnoreAudioFocusAvailable: Boolean,
    val beatEffects: BeatEffectsState,
    val countInBars: Int,
    val playbackControls: PlaybackControls,
    val showCrashSimulationButtons: Boolean,
)

data class BeatEffectsState(val flash: Boolean, val vibrate: Boolean)
