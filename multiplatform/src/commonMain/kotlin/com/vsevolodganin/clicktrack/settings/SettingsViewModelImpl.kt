package com.vsevolodganin.clicktrack.settings

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.essenty.lifecycle.doOnPause
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.common.ApplicationBuildConfig
import com.vsevolodganin.clicktrack.common.LinkOpener
import com.vsevolodganin.clicktrack.common.ProjectLinks
import com.vsevolodganin.clicktrack.common.storeReviewUrl
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.metronome.TempoStep
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.settings.debug.KotlinCrash
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository.Const.MAX_COUNT_IN_BARS
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@AssistedInject
class SettingsViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val userPreferences: UserPreferencesRepository,
    private val languageStore: LanguageStore,
    private val playerServiceAccess: PlayerServiceAccess,
    private val linkOpenerProvider: () -> LinkOpener,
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

    private val appearance = combine(
        userPreferences.theme.flow,
        languageStore.appLanguage,
        ::Appearance,
    )

    private val feedback = combine(
        userPreferences.flashOnBeat.flow,
        userPreferences.vibrateOnBeat.flow,
        userPreferences.keepScreenOn.flow,
        userPreferences.ignoreAudioFocus.flow,
        userPreferences.visualOffset.flow,
    ) { flashOnBeat, vibrateOnBeat, keepScreenOn, ignoreAudioFocus, visualOffset ->
        { state: SettingsState ->
            state.copy(
                flashOnBeat = flashOnBeat,
                vibrateOnBeat = vibrateOnBeat,
                keepScreenOn = keepScreenOn,
                ignoreAudioFocus = ignoreAudioFocus,
                visualOffset = visualOffset,
            )
        }
    }

    private val practice = combine(
        userPreferences.tempoStep.flow,
        userPreferences.countInBars.flow,
        userPreferences.selectedSoundsId.flow,
        playerServiceAccess.playbackState().map { it?.id is ClickTrackId.Builtin.ClickSoundsTest }.distinctUntilChanged(),
    ) { tempoStep, countInBars, selectedSounds, isSoundPreviewPlaying ->
        { state: SettingsState ->
            state.copy(
                tempoStep = tempoStep,
                countInBars = countInBars,
                selectedSounds = selectedSounds,
                isSoundPreviewPlaying = isSoundPreviewPlaying,
            )
        }
    }

    override val state: StateFlow<SettingsState> = combine(appearance, feedback, practice) { appearance, feedback, practice ->
        practice(feedback(baseState(appearance)))
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = initialState(),
    )

    init {
        lifecycle.doOnPause {
            if (state.value.isSoundPreviewPlaying) {
                playerServiceAccess.stop()
            }
        }
    }

    override fun onBackClick() = navigation.pop()

    override fun onThemeChange(theme: Theme) {
        userPreferences.theme.value = theme
    }

    override fun onLanguageChange(language: AppLanguage) {
        languageStore.appLanguage.value = language
    }

    override fun onIgnoreAudioFocusChange(ignoreAudioFocus: Boolean) {
        userPreferences.ignoreAudioFocus.value = ignoreAudioFocus
    }

    override fun onFlashOnBeatChange(flashOnBeat: Boolean) {
        userPreferences.flashOnBeat.value = flashOnBeat
    }

    override fun onVibrateOnBeatChange(vibrateOnBeat: Boolean) {
        userPreferences.vibrateOnBeat.value = vibrateOnBeat
    }

    override fun onKeepScreenOnChange(keepScreenOn: Boolean) {
        userPreferences.keepScreenOn.value = keepScreenOn
    }

    override fun onSoundClick() = navigation.pushNew(ScreenConfiguration.SoundLibrary)

    override fun onSoundPreviewToggle() {
        if (state.value.isSoundPreviewPlaying) {
            playerServiceAccess.stop()
        } else {
            val soundsId = userPreferences.selectedSoundsId.value
            playerServiceAccess.start(ClickTrackId.Builtin.ClickSoundsTest(soundsId), soundsId = soundsId)
        }
    }

    override fun onVisualOffsetClick() = navigation.pushNew(ScreenConfiguration.AudioOffsetCalibration)

    override fun onTempoStepChange(tempoStep: TempoStep) {
        userPreferences.tempoStep.value = tempoStep
    }

    override fun onCountInBarsChange(countInBars: Int) {
        userPreferences.countInBars.value = countInBars.coerceIn(0, MAX_COUNT_IN_BARS)
    }

    override fun onRateClick() = linkOpenerProvider().url(storeReviewUrl)

    override fun onFeedbackClick() = linkOpenerProvider().email(ProjectLinks.EMAIL)

    override fun onSourceCodeClick() = linkOpenerProvider().url(ProjectLinks.GITHUB_PROJECT)

    override fun onKotlinExceptionClick() {
        kotlinCrashProvider()()
    }

    override fun onNonFatalClick() {
        logger.logError("TEST", "This is test non-fatal", RuntimeException("This is test exception"))
    }

    private fun baseState(appearance: Appearance) = SettingsState(
        theme = appearance.theme,
        language = appearance.language,
        ignoreAudioFocus = userPreferences.ignoreAudioFocus.value,
        showCrashSimulationButtons = applicationBuildConfig.isDebug,
        versionName = applicationBuildConfig.versionName,
        maxCountInBars = MAX_COUNT_IN_BARS,
    )

    private fun initialState() = baseState(Appearance(userPreferences.theme.value, languageStore.appLanguage.value)).copy(
        selectedSounds = userPreferences.selectedSoundsId.value,
        flashOnBeat = userPreferences.flashOnBeat.value,
        vibrateOnBeat = userPreferences.vibrateOnBeat.value,
        keepScreenOn = userPreferences.keepScreenOn.value,
        visualOffset = userPreferences.visualOffset.value,
        tempoStep = userPreferences.tempoStep.value,
        countInBars = userPreferences.countInBars.value,
    )

    private data class Appearance(val theme: Theme, val language: AppLanguage)
}
