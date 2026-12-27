package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.feedback.BeatEffectsSettings
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.player.availablePlaybackControls
import com.vsevolodganin.clicktrack.player.canPlayWithOtherAudio
import com.vsevolodganin.clicktrack.player.defaultPlaybackControls
import com.vsevolodganin.clicktrack.settings.debug.KotlinCrash
import com.vsevolodganin.clicktrack.testutil.MainDispatcherTest
import com.vsevolodganin.clicktrack.testutil.RecordingScreenNavigation
import com.vsevolodganin.clicktrack.testutil.TestComponentContext
import com.vsevolodganin.clicktrack.testutil.TestUserPreferences
import com.vsevolodganin.clicktrack.testutil.awaitValue
import com.vsevolodganin.clicktrack.testutil.createTestApplicationBuildConfig
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.utils.log.Logger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SettingsViewModelImplTest : MainDispatcherTest() {
    private class RecordingLogger : Logger {
        val errors = mutableListOf<Triple<String, String, Throwable?>>()

        override fun logError(tag: String, message: String) {
            errors += Triple(tag, message, null)
        }

        override fun logError(tag: String, message: String, throwable: Throwable?) {
            errors += Triple(tag, message, throwable)
        }
    }

    private val navigation = RecordingScreenNavigation(listOf(ScreenConfiguration.ClickTrackList, ScreenConfiguration.Settings))
    private val preferences = TestUserPreferences().repository
    private val languageStore = object : LanguageStore {
        override val appLanguage = MutableStateFlow(AppLanguage.SYSTEM)
    }
    private val logger = RecordingLogger()
    private val buildConfig = createTestApplicationBuildConfig()

    private val viewModel = SettingsViewModelImpl(
        componentContext = TestComponentContext().context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        languageStore = languageStore,
        kotlinCrashProvider = { KotlinCrash() },
        logger = logger,
        applicationBuildConfig = buildConfig,
    )

    @Test
    fun `given default settings when reading state then defaults are shown`() {
        val state = viewModel.state

        val value = state.value

        assertEquals(
            SettingsState(
                theme = Theme.SYSTEM,
                ignoreAudioFocus = false,
                isIgnoreAudioFocusAvailable = defaultPlaybackControls.canPlayWithOtherAudio,
                language = AppLanguage.SYSTEM,
                screenOnMode = ScreenOnMode.WHEN_PLAYING,
                beatEffects = BeatEffectsSettings(flash = false, vibrate = false),
                areBeatEffectsAvailable = true,
                countInBars = 0,
                playbackControls = defaultPlaybackControls,
                showCrashSimulationButtons = buildConfig.isDebug,
            ),
            value,
        )
    }

    @Test
    fun `given settings screen when back is clicked then screen is popped`() {
        val stackBefore = navigation.stack

        viewModel.onBackClick()

        assertEquals(stackBefore.dropLast(1), navigation.stack)
    }

    @Test
    fun `given settings when theme is changed then it is stored and shown`() = runTest {
        val theme = Theme.DARK

        viewModel.onThemeChange(theme)

        viewModel.state.awaitValue { it.theme == Theme.DARK }
        assertEquals(Theme.DARK, preferences.theme.value)
    }

    @Test
    fun `given settings when language is changed then it is stored and shown`() = runTest {
        val language = AppLanguage.RUSSIAN

        viewModel.onLanguageChange(language)

        viewModel.state.awaitValue { it.language == AppLanguage.RUSSIAN }
        assertEquals(AppLanguage.RUSSIAN, languageStore.appLanguage.value)
    }

    @Test
    fun `given settings when ignoring audio focus then it is stored and shown`() = runTest {
        val ignore = true
        preferences.playbackControls.value = PlaybackControls.NOTIFICATION

        viewModel.onIgnoreAudioFocusChange(ignore)

        viewModel.state.awaitValue { it.ignoreAudioFocus }
        assertEquals(true, preferences.ignoreAudioFocus.value)
    }

    @Test
    fun `given settings when count in is changed then it is stored and shown`() = runTest {
        val bars = 2

        viewModel.onCountInBarsChange(bars)

        viewModel.state.awaitValue { it.countInBars == 2 }
        assertEquals(2, preferences.countInBars.value)
    }

    @Test
    fun `given settings when playback controls are changed then they are stored and shown`() = runTest {
        val controls = availablePlaybackControls.first { it != defaultPlaybackControls }

        viewModel.onPlaybackControlsChange(controls)

        viewModel.state.awaitValue { it.playbackControls == controls }
        assertEquals(controls, preferences.playbackControls.value)
    }

    @Test
    fun `given settings when flash on beat is turned on then it is stored and shown`() = runTest {
        val flash = true

        viewModel.onFlashOnBeatChange(flash)

        viewModel.state.awaitValue { it.beatEffects == BeatEffectsSettings(flash = true, vibrate = false) }
        assertEquals(true, preferences.flashOnBeat.value)
    }

    @Test
    fun `given settings when vibration on beat is turned on then it is stored and shown`() = runTest {
        val vibrate = true

        viewModel.onVibrateOnBeatChange(vibrate)

        viewModel.state.awaitValue { it.beatEffects == BeatEffectsSettings(flash = false, vibrate = true) }
        assertEquals(true, preferences.vibrateOnBeat.value)
    }

    @Test
    fun `given settings when screen on mode is changed then it is stored and shown`() = runTest {
        val mode = ScreenOnMode.WHEN_APP_IS_OPEN

        viewModel.onScreenOnModeChange(mode)

        viewModel.state.awaitValue { it.screenOnMode == mode && it.areBeatEffectsAvailable }
        assertEquals(mode, preferences.screenOnMode.value)
    }

    @Test
    fun `given beat effects on when keeping the screen on is turned off then they show as off but stay saved`() = runTest {
        preferences.flashOnBeat.value = true
        preferences.vibrateOnBeat.value = true

        viewModel.onScreenOnModeChange(ScreenOnMode.OFF)

        val state = viewModel.state.awaitValue { !it.areBeatEffectsAvailable }
        assertEquals(BeatEffectsSettings(flash = false, vibrate = false), state.beatEffects)
        assertEquals(true, preferences.flashOnBeat.value)
        assertEquals(true, preferences.vibrateOnBeat.value)
    }

    @Test
    fun `given screen is not kept on when beat effects are turned on then nothing is stored`() {
        preferences.screenOnMode.value = ScreenOnMode.OFF

        viewModel.onFlashOnBeatChange(true)
        viewModel.onVibrateOnBeatChange(true)

        assertEquals(false, preferences.flashOnBeat.value)
        assertEquals(false, preferences.vibrateOnBeat.value)
    }

    @Test
    fun `given debug settings when kotlin exception is requested then crash is thrown`() {
        val settings = viewModel

        assertFailsWith<RuntimeException> { settings.onKotlinExceptionClick() }
    }

    @Test
    fun `given debug settings when non fatal is requested then error is logged`() {
        val settings = viewModel

        settings.onNonFatalClick()

        assertEquals("TEST", logger.errors.single().first)
    }
}
