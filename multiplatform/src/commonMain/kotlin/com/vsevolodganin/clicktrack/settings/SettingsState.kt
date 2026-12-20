package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.metronome.TempoStep
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.theme.Theme
import kotlin.time.Duration

data class SettingsState(
    val theme: Theme,
    val language: AppLanguage,
    val ignoreAudioFocus: Boolean,
    val showCrashSimulationButtons: Boolean,
    val versionName: String = "",
    val selectedSounds: ClickSoundsId? = null,
    val isSoundPreviewPlaying: Boolean = false,
    val flashOnBeat: Boolean = false,
    val vibrateOnBeat: Boolean = false,
    val keepScreenOn: Boolean = true,
    val visualOffset: Duration = Duration.ZERO,
    val tempoStep: TempoStep = TempoStep.ONE,
    val countInBars: Int = 0,
    val maxCountInBars: Int = 4,
)
