package com.vsevolodganin.clicktrack.ui.screen

import com.vsevolodganin.clicktrack.about.AboutState
import com.vsevolodganin.clicktrack.about.AboutViewModel
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModel
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.settings.SettingsState
import com.vsevolodganin.clicktrack.settings.SettingsViewModel
import com.vsevolodganin.clicktrack.soundlibrary.SelectableClickSoundsItem
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryState
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryViewModel
import com.vsevolodganin.clicktrack.testutil.ComposeTest
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_2
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test

class SimpleScreensInteractionTest : ComposeTest() {
    @Test
    fun `given about screen when clicking every control then buttons are handled`() {
        val viewModel = mockk<AboutViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(AboutState(displayVersion = "1.0"))
        }
        composeRule.setContent { ClickTrackTheme { AboutScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onHomeClick()
            viewModel.onTwitterClick()
            viewModel.onEmailClick()
        }
    }

    @Test
    fun `given click track list when clicking every control then menu add and items are handled`() {
        val viewModel = mockk<ClickTrackListViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(ClickTrackListState(listOf(PREVIEW_CLICK_TRACK_1, PREVIEW_CLICK_TRACK_2)))
        }
        composeRule.setContent { ClickTrackTheme { ClickTrackListScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onMenuClick()
            viewModel.onAddClick()
            viewModel.onItemClick(PREVIEW_CLICK_TRACK_1.id)
        }
    }

    @Test
    fun `given settings screen when clicking every control then back and audio focus are handled`() {
        val viewModel = mockk<SettingsViewModel>(relaxed = true) {
            every { state } returns
                MutableStateFlow(
                    SettingsState(
                        theme = Theme.SYSTEM,
                        language = AppLanguage.SYSTEM,
                        ignoreAudioFocus = false,
                        showCrashSimulationButtons = true,
                    ),
                )
        }
        composeRule.setContent { ClickTrackTheme { SettingsScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onIgnoreAudioFocusChange(true)
            viewModel.onKotlinExceptionClick()
            viewModel.onNonFatalClick()
        }
    }

    @Test
    fun `given sound library when clicking every control then selection test and add are handled`() {
        val viewModel = mockk<SoundLibraryViewModel>(relaxed = true) {
            every { state } returns MutableStateFlow(
                SoundLibraryState(
                    listOf(
                        SelectableClickSoundsItem.Builtin(BuiltinClickSounds.BEEP, selected = true),
                        SelectableClickSoundsItem.UserDefined(
                            ClickSoundsId.Database(1),
                            "strong",
                            "weak",
                            hasError = false,
                            isPlaying = false,
                            selected = false,
                        ),
                        SelectableClickSoundsItem.UserDefined(
                            ClickSoundsId.Database(2),
                            "strong",
                            "weak",
                            hasError = true,
                            isPlaying = true,
                            selected = false,
                        ),
                    ),
                ),
            )
        }
        composeRule.setContent { ClickTrackTheme { SoundLibraryScreenView(viewModel) } }

        clickEach()

        verify {
            viewModel.onBackClick()
            viewModel.onAddNewClick()
            viewModel.onItemClick(ClickSoundsId.Database(1))
            viewModel.onItemSoundTestToggle(ClickSoundsId.Database(1))
        }
    }
}
