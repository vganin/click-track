package com.vsevolodganin.clicktrack.settings

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.feedback.beatEffects
import com.vsevolodganin.clicktrack.feedback.beatEffectsFlow
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.player.canPlayWithOtherAudio
import com.vsevolodganin.clicktrack.player.orAvailable
import com.vsevolodganin.clicktrack.player.playsWithOtherAudio
import com.vsevolodganin.clicktrack.player.playsWithOtherAudioFlow
import com.vsevolodganin.clicktrack.settings.debug.KotlinCrash
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@AssistedInject
class SettingsViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val userPreferences: UserPreferencesRepository,
    private val languageStore: LanguageStore,
    private val kotlinCrashProvider: () -> KotlinCrash,
    private val logger: Logger,
    private val applicationBuildConfig: ApplicationBuildConfig,
) : SettingsViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): SettingsViewModelImpl
    }

    private val scope = coroutineScope()

    override val state: StateFlow<SettingsState> = combine(
        userPreferences.theme.flow,
        userPreferences.playsWithOtherAudioFlow,
        languageStore.appLanguage,
        userPreferences.playbackControls.flow,
        combine(userPreferences.screenOnMode.flow, userPreferences.beatEffectsFlow, userPreferences.countInBars.flow, ::Triple),
    ) { theme, ignoreAudioFocus, language, playbackControls, (screenOnMode, beatEffects, countInBars) ->
        SettingsState(
            theme = theme,
            ignoreAudioFocus = ignoreAudioFocus,
            isIgnoreAudioFocusAvailable = playbackControls.orAvailable().canPlayWithOtherAudio,
            language = language,
            screenOnMode = screenOnMode,
            beatEffects = beatEffects,
            areBeatEffectsAvailable = screenOnMode.allowsBeatEffects,
            countInBars = countInBars,
            playbackControls = playbackControls.orAvailable(),
            showCrashSimulationButtons = applicationBuildConfig.isDebug,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsState(
            theme = userPreferences.theme.value,
            ignoreAudioFocus = userPreferences.playsWithOtherAudio,
            isIgnoreAudioFocusAvailable = userPreferences.playbackControls.value.orAvailable().canPlayWithOtherAudio,
            language = languageStore.appLanguage.value,
            screenOnMode = userPreferences.screenOnMode.value,
            beatEffects = userPreferences.beatEffects,
            areBeatEffectsAvailable = userPreferences.screenOnMode.value.allowsBeatEffects,
            countInBars = userPreferences.countInBars.value,
            playbackControls = userPreferences.playbackControls.value.orAvailable(),
            showCrashSimulationButtons = applicationBuildConfig.isDebug,
        ),
    )

    override fun onBackClick() = navigation.pop()

    override fun onThemeChange(theme: Theme) {
        userPreferences.theme.value = theme
    }

    override fun onLanguageChange(language: AppLanguage) {
        languageStore.appLanguage.value = language
    }

    override fun onIgnoreAudioFocusChange(ignoreAudioFocus: Boolean) {
        if (userPreferences.playbackControls.value.orAvailable().canPlayWithOtherAudio) {
            userPreferences.ignoreAudioFocus.value = ignoreAudioFocus
        }
    }

    override fun onScreenOnModeChange(screenOnMode: ScreenOnMode) {
        userPreferences.screenOnMode.value = screenOnMode
    }

    override fun onFlashOnBeatChange(flashOnBeat: Boolean) {
        if (userPreferences.screenOnMode.value.allowsBeatEffects) userPreferences.flashOnBeat.value = flashOnBeat
    }

    override fun onVibrateOnBeatChange(vibrateOnBeat: Boolean) {
        if (userPreferences.screenOnMode.value.allowsBeatEffects) userPreferences.vibrateOnBeat.value = vibrateOnBeat
    }

    override fun onCountInBarsChange(bars: Int) {
        userPreferences.countInBars.value = bars
    }

    override fun onPlaybackControlsChange(playbackControls: PlaybackControls) {
        userPreferences.playbackControls.value = playbackControls
    }

    override fun onKotlinExceptionClick() {
        kotlinCrashProvider()()
    }

    override fun onNonFatalClick() {
        logger.logError("TEST", "This is test non-fatal", RuntimeException("This is test exception"))
    }
}
