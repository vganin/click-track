package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.feedback.BeatEffectsSettings
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.theme.Theme

data class SettingsState(
    val theme: Theme,
    val language: AppLanguage,
    val ignoreAudioFocus: Boolean,
    val isIgnoreAudioFocusAvailable: Boolean,
    val screenOnMode: ScreenOnMode,
    val beatEffects: BeatEffectsSettings,
    val areBeatEffectsAvailable: Boolean,
    val countInBars: Int,
    val playbackControls: PlaybackControls,
    val showCrashSimulationButtons: Boolean,
)
