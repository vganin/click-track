package com.vsevolodganin.clicktrack.settings

import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.language.LanguageStore
import com.vsevolodganin.clicktrack.list.MetronomeShortcutMode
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
                language = AppLanguage.SYSTEM,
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

        viewModel.onIgnoreAudioFocusChange(ignore)

        viewModel.state.awaitValue { it.ignoreAudioFocus }
        assertEquals(true, preferences.ignoreAudioFocus.value)
    }

    @Test
    fun `given settings when hiding metronome from home then shortcut is hidden and shown as off`() = runTest {
        val show = false

        viewModel.onShowMetronomeOnHomeChange(show)

        viewModel.state.awaitValue { !it.showMetronomeOnHome }
        assertEquals(MetronomeShortcutMode.HIDDEN, preferences.metronomeShortcut.value)
    }

    @Test
    fun `given hidden metronome shortcut when showing it on home then it is expanded`() = runTest {
        preferences.metronomeShortcut.value = MetronomeShortcutMode.HIDDEN

        viewModel.onShowMetronomeOnHomeChange(true)

        viewModel.state.awaitValue { it.showMetronomeOnHome }
        assertEquals(MetronomeShortcutMode.EXPANDED, preferences.metronomeShortcut.value)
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
