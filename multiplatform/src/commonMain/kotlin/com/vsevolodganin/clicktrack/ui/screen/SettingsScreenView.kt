package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_beat_effects_unavailable
import clicktrack.multiplatform.generated.resources.settings_count_in
import clicktrack.multiplatform.generated.resources.settings_count_in_description
import clicktrack.multiplatform.generated.resources.settings_count_in_off
import clicktrack.multiplatform.generated.resources.settings_flash_on_beat
import clicktrack.multiplatform.generated.resources.settings_flash_on_beat_description
import clicktrack.multiplatform.generated.resources.settings_ignore_audio_focus
import clicktrack.multiplatform.generated.resources.settings_ignore_audio_focus_description
import clicktrack.multiplatform.generated.resources.settings_ignore_audio_focus_unavailable
import clicktrack.multiplatform.generated.resources.settings_language
import clicktrack.multiplatform.generated.resources.settings_language_system
import clicktrack.multiplatform.generated.resources.settings_language_system_english
import clicktrack.multiplatform.generated.resources.settings_language_system_russian
import clicktrack.multiplatform.generated.resources.settings_playback
import clicktrack.multiplatform.generated.resources.settings_screen_on
import clicktrack.multiplatform.generated.resources.settings_screen_on_app_open
import clicktrack.multiplatform.generated.resources.settings_screen_on_app_open_description
import clicktrack.multiplatform.generated.resources.settings_screen_on_off
import clicktrack.multiplatform.generated.resources.settings_screen_on_off_description
import clicktrack.multiplatform.generated.resources.settings_screen_on_playing
import clicktrack.multiplatform.generated.resources.settings_screen_on_playing_description
import clicktrack.multiplatform.generated.resources.settings_screen_title
import clicktrack.multiplatform.generated.resources.settings_theme
import clicktrack.multiplatform.generated.resources.settings_theme_dark_description
import clicktrack.multiplatform.generated.resources.settings_theme_light_description
import clicktrack.multiplatform.generated.resources.settings_theme_system_description
import clicktrack.multiplatform.generated.resources.settings_vibrate_on_beat
import clicktrack.multiplatform.generated.resources.settings_vibrate_on_beat_description
import com.vsevolodganin.clicktrack.feedback.BeatEffectsSettings
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.player.PlaybackControls
import com.vsevolodganin.clicktrack.player.availablePlaybackControls
import com.vsevolodganin.clicktrack.player.defaultPlaybackControls
import com.vsevolodganin.clicktrack.player.playbackControlsTexts
import com.vsevolodganin.clicktrack.settings.ScreenOnMode
import com.vsevolodganin.clicktrack.settings.SettingsState
import com.vsevolodganin.clicktrack.settings.SettingsViewModel
import com.vsevolodganin.clicktrack.settings.allowsBeatEffects
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.theme.themeAutoDescription
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.SegmentedChoice
import com.vsevolodganin.clicktrack.ui.piece.ThemeChooser
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreenView(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.settings_screen_title)) },
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun Content(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val contentModifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 24.dp)

    if (isSystemInLandscape()) {
        Row(modifier = contentModifier, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            ThemeSection(viewModel, state, Modifier.weight(1f))
            OtherSections(viewModel, state, Modifier.weight(1f))
        }
    } else {
        Column(modifier = contentModifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
            ThemeSection(viewModel, state)
            OtherSections(viewModel, state)
        }
    }
}

@Composable
private fun ThemeSection(viewModel: SettingsViewModel, state: SettingsState, modifier: Modifier = Modifier) {
    Section(title = stringResource(Res.string.settings_theme), modifier = modifier) {
        ThemeChooser(selected = state.theme, onSelect = viewModel::onThemeChange)
        Text(
            text = state.theme.description(),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            minLines = 2,
        )
    }
}

@Composable
private fun OtherSections(viewModel: SettingsViewModel, state: SettingsState, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Section(title = stringResource(Res.string.settings_language)) {
            SegmentedChoice(
                options = AppLanguage.entries,
                selected = state.language,
                onSelect = viewModel::onLanguageChange,
                label = { it.displayValue() },
            )
        }
        ScreenOnSection(viewModel, state)
        Section(title = stringResource(Res.string.settings_playback)) {
            SwitchCard(
                title = stringResource(Res.string.settings_ignore_audio_focus),
                description = stringResource(Res.string.settings_ignore_audio_focus_description),
                isChecked = state.ignoreAudioFocus,
                onCheckedChange = viewModel::onIgnoreAudioFocusChange,
                unavailabilityReason = if (state.isIgnoreAudioFocusAvailable) {
                    null
                } else {
                    stringResource(Res.string.settings_ignore_audio_focus_unavailable)
                },
            )
        }
        CountInSection(selectedBars = state.countInBars, onSelect = viewModel::onCountInBarsChange)
        PlaybackControlsSection(selected = state.playbackControls, onSelect = viewModel::onPlaybackControlsChange)
        if (state.showCrashSimulationButtons) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Button(onClick = viewModel::onKotlinExceptionClick) {
                    Text("Kotlin exception crash")
                }
                Button(onClick = viewModel::onNonFatalClick) {
                    Text("Non-fatal")
                }
            }
        }
    }
}

@Composable
private fun ScreenOnSection(viewModel: SettingsViewModel, state: SettingsState) {
    val unavailabilityReason = if (state.areBeatEffectsAvailable) null else stringResource(Res.string.settings_beat_effects_unavailable)
    Section(title = stringResource(Res.string.settings_screen_on)) {
        SegmentedChoice(
            options = ScreenOnMode.entries,
            selected = state.screenOnMode,
            onSelect = viewModel::onScreenOnModeChange,
            label = { it.displayValue() },
        )
        OptionDescription(state.screenOnMode.description())
        Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SwitchCard(
                title = stringResource(Res.string.settings_flash_on_beat),
                description = stringResource(Res.string.settings_flash_on_beat_description),
                isChecked = state.beatEffects.flash,
                onCheckedChange = viewModel::onFlashOnBeatChange,
                unavailabilityReason = unavailabilityReason,
            )
            SwitchCard(
                title = stringResource(Res.string.settings_vibrate_on_beat),
                description = stringResource(Res.string.settings_vibrate_on_beat_description),
                isChecked = state.beatEffects.vibrate,
                onCheckedChange = viewModel::onVibrateOnBeatChange,
                unavailabilityReason = unavailabilityReason,
            )
        }
    }
}

@Composable
private fun CountInSection(selectedBars: Int, onSelect: (Int) -> Unit) {
    Section(title = stringResource(Res.string.settings_count_in)) {
        SegmentedChoice(
            options = UserPreferencesRepository.Const.COUNT_IN_BARS_RANGE.toList(),
            selected = selectedBars,
            onSelect = onSelect,
            label = { bars -> if (bars == 0) stringResource(Res.string.settings_count_in_off) else bars.toString() },
        )
        Text(
            text = stringResource(Res.string.settings_count_in_description),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PlaybackControlsSection(selected: PlaybackControls, onSelect: (PlaybackControls) -> Unit) {
    val texts = playbackControlsTexts
    Section(title = stringResource(texts.title)) {
        SegmentedChoice(
            options = availablePlaybackControls,
            selected = selected,
            onSelect = onSelect,
            label = { stringResource(texts.of(it).label) },
        )
        OptionDescription(stringResource(texts.of(selected).description))
    }
}

@Composable
private fun OptionDescription(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .animateContentSize()
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Section(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier = modifier) {
        Text(
            text = title,
            modifier = Modifier
                .padding(bottom = 12.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
        )
        content()
    }
}

@Composable
private fun SwitchCard(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    unavailabilityReason: String? = null,
) {
    val isEnabled = unavailabilityReason == null
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .toggleable(value = isChecked, enabled = isEnabled, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.alpha(if (isEnabled) 1f else DISABLED_ALPHA)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (unavailabilityReason != null) {
                    Text(
                        text = unavailabilityReason,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Switch(checked = isChecked, onCheckedChange = null, enabled = isEnabled)
        }
    }
}

private const val DISABLED_ALPHA = 0.38f

@Composable
private fun Theme.description(): String = when (this) {
    Theme.LIGHT -> Res.string.settings_theme_light_description
    Theme.DARK -> Res.string.settings_theme_dark_description
    Theme.SYSTEM -> Res.string.settings_theme_system_description
    Theme.AUTO -> themeAutoDescription
}.let { stringResource(it) }

@Composable
private fun AppLanguage.displayValue(): String = when (this) {
    AppLanguage.SYSTEM -> Res.string.settings_language_system
    AppLanguage.ENGLISH -> Res.string.settings_language_system_english
    AppLanguage.RUSSIAN -> Res.string.settings_language_system_russian
}.let { stringResource(it) }

@Composable
private fun ScreenOnMode.displayValue(): String = when (this) {
    ScreenOnMode.OFF -> Res.string.settings_screen_on_off
    ScreenOnMode.WHEN_PLAYING -> Res.string.settings_screen_on_playing
    ScreenOnMode.WHEN_APP_IS_OPEN -> Res.string.settings_screen_on_app_open
}.let { stringResource(it) }

@Composable
private fun ScreenOnMode.description(): String = when (this) {
    ScreenOnMode.OFF -> Res.string.settings_screen_on_off_description
    ScreenOnMode.WHEN_PLAYING -> Res.string.settings_screen_on_playing_description
    ScreenOnMode.WHEN_APP_IS_OPEN -> Res.string.settings_screen_on_app_open_description
}.let { stringResource(it) }

@Preview
@Composable
fun SettingsScreenPreview() = SettingsScreenPreview(isIgnoreAudioFocusAvailable = true)

@Preview
@Composable
private fun UnavailableOtherAudioPreview() = SettingsScreenPreview(isIgnoreAudioFocusAvailable = false)

@Preview
@Composable
fun SettingsScreenOffPreview() = SettingsScreenPreview(isIgnoreAudioFocusAvailable = true, screenOnMode = ScreenOnMode.OFF)

@Composable
private fun SettingsScreenPreview(
    isIgnoreAudioFocusAvailable: Boolean,
    screenOnMode: ScreenOnMode = ScreenOnMode.WHEN_PLAYING,
) = ClickTrackTheme {
    SettingsScreenView(
        viewModel = object : SettingsViewModel {
            override val state: StateFlow<SettingsState> = MutableStateFlow(
                SettingsState(
                    theme = Theme.SYSTEM,
                    ignoreAudioFocus = false,
                    isIgnoreAudioFocusAvailable = isIgnoreAudioFocusAvailable,
                    screenOnMode = screenOnMode,
                    beatEffects = BeatEffectsSettings(flash = false, vibrate = false),
                    areBeatEffectsAvailable = screenOnMode.allowsBeatEffects,
                    countInBars = 1,
                    playbackControls = defaultPlaybackControls,
                    language = AppLanguage.SYSTEM,
                    showCrashSimulationButtons = false,
                ),
            )

            override fun onBackClick() = Unit

            override fun onThemeChange(theme: Theme) = Unit

            override fun onLanguageChange(language: AppLanguage) = Unit

            override fun onIgnoreAudioFocusChange(ignoreAudioFocus: Boolean) = Unit

            override fun onScreenOnModeChange(screenOnMode: ScreenOnMode) = Unit

            override fun onFlashOnBeatChange(flashOnBeat: Boolean) = Unit

            override fun onVibrateOnBeatChange(vibrateOnBeat: Boolean) = Unit

            override fun onCountInBarsChange(bars: Int) = Unit

            override fun onPlaybackControlsChange(playbackControls: PlaybackControls) = Unit

            override fun onKotlinExceptionClick() = Unit

            override fun onNonFatalClick() = Unit
        },
    )
}
