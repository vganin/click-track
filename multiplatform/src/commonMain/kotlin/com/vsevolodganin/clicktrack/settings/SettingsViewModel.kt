package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.metronome.TempoStep
import com.vsevolodganin.clicktrack.theme.Theme
import kotlinx.coroutines.flow.StateFlow

interface SettingsViewModel {
    val state: StateFlow<SettingsState>

    fun onBackClick()

    fun onThemeChange(theme: Theme)

    fun onLanguageChange(language: AppLanguage)

    fun onIgnoreAudioFocusChange(ignoreAudioFocus: Boolean)

    fun onFlashOnBeatChange(flashOnBeat: Boolean)

    fun onVibrateOnBeatChange(vibrateOnBeat: Boolean)

    fun onKeepScreenOnChange(keepScreenOn: Boolean)

    fun onSoundClick()

    fun onSoundPreviewToggle()

    fun onVisualOffsetClick()

    fun onTempoStepChange(tempoStep: TempoStep)

    fun onCountInBarsChange(countInBars: Int)

    fun onRateClick()

    fun onFeedbackClick()

    fun onSourceCodeClick()

    fun onKotlinExceptionClick()

    fun onNonFatalClick()
}
