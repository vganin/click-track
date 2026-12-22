package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.metronome.TempoStep
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.settings.debug.KotlinCrash
import com.vsevolodganin.clicktrack.testutil.FakePlayerServiceAccess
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
import kotlin.time.Duration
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
    private val player = FakePlayerServiceAccess()
    private val buildConfig = createTestApplicationBuildConfig()

    private val viewModel = SettingsViewModelImpl(
        componentContext = TestComponentContext().context,
        navigation = navigation.navigation,
        userPreferences = preferences,
        languageStore = languageStore,
        playerServiceAccess = player,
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
                language = AppLanguage.SYSTEM,
                showCrashSimulationButtons = buildConfig.isDebug,
                selectedSounds = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP),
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

        viewModel.onIgnoreAudioFocusChange(ignore)

        viewModel.state.awaitValue { it.ignoreAudioFocus }
        assertEquals(true, preferences.ignoreAudioFocus.value)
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

    @Test
    fun `given settings when flash on beat is enabled then it is stored and shown`() = runTest {
        val flash = true

        viewModel.onFlashOnBeatChange(flash)

        viewModel.state.awaitValue { it.flashOnBeat }
        assertEquals(true, preferences.flashOnBeat.value)
    }

    @Test
    fun `given settings when vibrate on beat is enabled then it is stored and shown`() = runTest {
        val vibrate = true

        viewModel.onVibrateOnBeatChange(vibrate)

        viewModel.state.awaitValue { it.vibrateOnBeat }
        assertEquals(true, preferences.vibrateOnBeat.value)
    }

    @Test
    fun `given settings when keep screen on is disabled then it is stored and shown`() = runTest {
        val keepScreenOn = false

        viewModel.onKeepScreenOnChange(keepScreenOn)

        viewModel.state.awaitValue { !it.keepScreenOn }
        assertEquals(false, preferences.keepScreenOn.value)
    }

    @Test
    fun `given settings when tempo step is changed then it is stored and shown`() = runTest {
        val step = TempoStep.FIVE

        viewModel.onTempoStepChange(step)

        viewModel.state.awaitValue { it.tempoStep == TempoStep.FIVE }
        assertEquals(TempoStep.FIVE, preferences.tempoStep.value)
    }

    @Test
    fun `given settings when count in is increased beyond max then it is clamped`() = runTest {
        val bars = 10

        viewModel.onCountInBarsChange(bars)

        viewModel.state.awaitValue { it.countInBars == it.maxCountInBars }
        assertEquals(4, preferences.countInBars.value)
    }

    @Test
    fun `given settings when count in is decreased below zero then it is clamped`() = runTest {
        preferences.countInBars.value = 1

        viewModel.onCountInBarsChange(-1)

        assertEquals(0, preferences.countInBars.value)
    }

    @Test
    fun `given selected sounds when preview is toggled then sound test starts with them`() {
        val soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES)
        preferences.selectedSoundsId.value = soundsId

        viewModel.onSoundPreviewToggle()

        val call = player.calls.single() as FakePlayerServiceAccess.Call.Start
        assertEquals(soundsId, call.soundsId)
        assertEquals(soundsId, (call.id as ClickTrackId.Builtin.ClickSoundsTest).soundsId)
    }

    @Test
    fun `given sound preview playing when preview is toggled then playback stops`() = runTest {
        val soundsId = ClickSoundsId.Builtin(BuiltinClickSounds.BEEP)
        player.playbackState.value = PlaybackState(ClickTrackId.Builtin.ClickSoundsTest(soundsId), PlayProgress(Duration.ZERO))
        viewModel.state.awaitValue { it.isSoundPreviewPlaying }

        viewModel.onSoundPreviewToggle()

        assertEquals(listOf<FakePlayerServiceAccess.Call>(FakePlayerServiceAccess.Call.Stop), player.calls)
    }

    @Test
    fun `given settings when click sound is clicked then sound library is pushed`() {
        val settings = viewModel

        settings.onSoundClick()

        assertEquals(ScreenConfiguration.SoundLibrary, navigation.stack.last())
    }

    @Test
    fun `given settings when audio offset is clicked then calibration is pushed`() {
        val settings = viewModel

        settings.onVisualOffsetClick()

        assertEquals(ScreenConfiguration.AudioOffsetCalibration, navigation.stack.last())
    }

    @Test
    fun `given settings when about is clicked then about is pushed`() {
        val settings = viewModel

        settings.onAboutClick()

        assertEquals(ScreenConfiguration.About, navigation.stack.last())
    }
}
