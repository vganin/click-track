package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_click_sound
import clicktrack.multiplatform.generated.resources.settings_click_sound_custom
import clicktrack.multiplatform.generated.resources.settings_click_sound_preview
import clicktrack.multiplatform.generated.resources.settings_click_sound_stop_preview
import clicktrack.multiplatform.generated.resources.settings_count_in
import clicktrack.multiplatform.generated.resources.settings_count_in_bars
import clicktrack.multiplatform.generated.resources.settings_count_in_decrease
import clicktrack.multiplatform.generated.resources.settings_count_in_description
import clicktrack.multiplatform.generated.resources.settings_count_in_increase
import clicktrack.multiplatform.generated.resources.settings_count_in_off
import clicktrack.multiplatform.generated.resources.settings_developer
import clicktrack.multiplatform.generated.resources.settings_feedback
import clicktrack.multiplatform.generated.resources.settings_flash_on_beat
import clicktrack.multiplatform.generated.resources.settings_flash_on_beat_description
import clicktrack.multiplatform.generated.resources.settings_ignore_audio_focus
import clicktrack.multiplatform.generated.resources.settings_ignore_audio_focus_description
import clicktrack.multiplatform.generated.resources.settings_keep_screen_on
import clicktrack.multiplatform.generated.resources.settings_keep_screen_on_description
import clicktrack.multiplatform.generated.resources.settings_language
import clicktrack.multiplatform.generated.resources.settings_language_sheet_note
import clicktrack.multiplatform.generated.resources.settings_language_system
import clicktrack.multiplatform.generated.resources.settings_language_system_english
import clicktrack.multiplatform.generated.resources.settings_language_system_russian
import clicktrack.multiplatform.generated.resources.settings_rate
import clicktrack.multiplatform.generated.resources.settings_screen_title
import clicktrack.multiplatform.generated.resources.settings_section_about
import clicktrack.multiplatform.generated.resources.settings_section_appearance
import clicktrack.multiplatform.generated.resources.settings_section_playback
import clicktrack.multiplatform.generated.resources.settings_section_practice
import clicktrack.multiplatform.generated.resources.settings_source_code
import clicktrack.multiplatform.generated.resources.settings_tempo_step
import clicktrack.multiplatform.generated.resources.settings_tempo_step_description
import clicktrack.multiplatform.generated.resources.settings_theme
import clicktrack.multiplatform.generated.resources.settings_theme_auto
import clicktrack.multiplatform.generated.resources.settings_theme_dark
import clicktrack.multiplatform.generated.resources.settings_theme_dark_description
import clicktrack.multiplatform.generated.resources.settings_theme_light
import clicktrack.multiplatform.generated.resources.settings_theme_light_description
import clicktrack.multiplatform.generated.resources.settings_theme_system
import clicktrack.multiplatform.generated.resources.settings_theme_system_description
import clicktrack.multiplatform.generated.resources.settings_version
import clicktrack.multiplatform.generated.resources.settings_vibrate_on_beat
import clicktrack.multiplatform.generated.resources.settings_vibrate_on_beat_description
import clicktrack.multiplatform.generated.resources.settings_visual_offset
import clicktrack.multiplatform.generated.resources.settings_visual_offset_description
import com.vsevolodganin.clicktrack.language.AppLanguage
import com.vsevolodganin.clicktrack.metronome.TempoStep
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.settings.SettingsState
import com.vsevolodganin.clicktrack.settings.SettingsViewModel
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.theme.themeAutoDescription
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.ExpandableChevron
import com.vsevolodganin.clicktrack.ui.piece.settings.LanguageSheet
import com.vsevolodganin.clicktrack.ui.piece.settings.LanguageSheetItem
import com.vsevolodganin.clicktrack.ui.piece.settings.SettingsDivider
import com.vsevolodganin.clicktrack.ui.piece.settings.SettingsHeader
import com.vsevolodganin.clicktrack.ui.piece.settings.SettingsRow
import com.vsevolodganin.clicktrack.ui.piece.settings.SettingsSection
import com.vsevolodganin.clicktrack.ui.piece.settings.SettingsSwitchRow
import com.vsevolodganin.clicktrack.ui.piece.settings.ThemeChooser
import com.vsevolodganin.clicktrack.ui.piece.settings.ThemeChooserItem
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlin.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.pluralStringResource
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
        val state by viewModel.state.collectAsState()
        var showLanguageSheet by rememberSaveable { mutableStateOf(false) }

        if (isSystemInLandscape()) {
            Row(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SettingsColumn(modifier = Modifier.weight(1f)) {
                    Header(state)
                    AppearanceSection(state, viewModel, onLanguageClick = { showLanguageSheet = true })
                    PracticeSection(state, viewModel)
                }
                SettingsColumn(modifier = Modifier.weight(1f)) {
                    PlaybackSection(state, viewModel)
                    AboutSection(viewModel)
                    DeveloperSection(state, viewModel)
                }
            }
        } else {
            SettingsColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
            ) {
                Header(state)
                AppearanceSection(state, viewModel, onLanguageClick = { showLanguageSheet = true })
                PlaybackSection(state, viewModel)
                PracticeSection(state, viewModel)
                AboutSection(viewModel)
                DeveloperSection(state, viewModel)
            }
        }

        if (showLanguageSheet) {
            LanguageSheet(
                title = stringResource(Res.string.settings_language),
                note = stringResource(Res.string.settings_language_sheet_note),
                items = AppLanguage.entries.map { LanguageSheetItem(it, it.displayValue(), it.subtitle()) },
                selected = state.language,
                onChoose = {
                    showLanguageSheet = false
                    viewModel.onLanguageChange(it)
                },
                onDismiss = { showLanguageSheet = false },
            )
        }
    }
}

@Composable
private fun SettingsColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        content()
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun Header(state: SettingsState) {
    SettingsHeader(
        title = APP_NAME,
        subtitle = stringResource(Res.string.settings_version, state.versionName),
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun AppearanceSection(state: SettingsState, viewModel: SettingsViewModel, onLanguageClick: () -> Unit) {
    SettingsSection(title = stringResource(Res.string.settings_section_appearance)) {
        SettingsRow(
            icon = Icons.Outlined.Contrast,
            title = stringResource(Res.string.settings_theme),
            description = state.theme.description(),
        )
        ThemeChooser(
            items = Theme.entries.map { ThemeChooserItem(it, it.displayValue()) },
            selected = state.theme,
            onChoose = viewModel::onThemeChange,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        )
        SettingsDivider()
        SettingsRow(
            icon = Icons.Outlined.Language,
            title = stringResource(Res.string.settings_language),
            modifier = Modifier.clickable(role = Role.Button, onClick = onLanguageClick),
        ) {
            Text(
                text = state.language.displayValue(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Chevron()
        }
    }
}

@Composable
private fun PlaybackSection(state: SettingsState, viewModel: SettingsViewModel) {
    SettingsSection(title = stringResource(Res.string.settings_section_playback)) {
        SettingsSwitchRow(
            icon = Icons.Outlined.LibraryMusic,
            title = stringResource(Res.string.settings_ignore_audio_focus),
            description = stringResource(Res.string.settings_ignore_audio_focus_description),
            checked = state.ignoreAudioFocus,
            onCheckedChange = viewModel::onIgnoreAudioFocusChange,
        )
        SettingsDivider()
        SettingsSwitchRow(
            icon = Icons.Outlined.FlashOn,
            title = stringResource(Res.string.settings_flash_on_beat),
            description = stringResource(Res.string.settings_flash_on_beat_description),
            checked = state.flashOnBeat,
            onCheckedChange = viewModel::onFlashOnBeatChange,
        )
        SettingsDivider()
        SettingsSwitchRow(
            icon = Icons.Outlined.Vibration,
            title = stringResource(Res.string.settings_vibrate_on_beat),
            description = stringResource(Res.string.settings_vibrate_on_beat_description),
            checked = state.vibrateOnBeat,
            onCheckedChange = viewModel::onVibrateOnBeatChange,
        )
        SettingsDivider()
        SettingsSwitchRow(
            icon = Icons.Outlined.LightMode,
            title = stringResource(Res.string.settings_keep_screen_on),
            description = stringResource(Res.string.settings_keep_screen_on_description),
            checked = state.keepScreenOn,
            onCheckedChange = viewModel::onKeepScreenOnChange,
        )
        SettingsDivider()
        SettingsRow(
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            title = stringResource(Res.string.settings_click_sound),
            description = state.selectedSounds?.displayValue(),
            modifier = Modifier.clickable(role = Role.Button, onClick = viewModel::onSoundClick),
        ) {
            FilledIconButton(onClick = viewModel::onSoundPreviewToggle) {
                Icon(
                    imageVector = if (state.isSoundPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (state.isSoundPreviewPlaying) {
                            Res.string.settings_click_sound_stop_preview
                        } else {
                            Res.string.settings_click_sound_preview
                        },
                    ),
                )
            }
        }
        SettingsDivider()
        SettingsRow(
            icon = Icons.Outlined.GraphicEq,
            title = stringResource(Res.string.settings_visual_offset),
            description = stringResource(Res.string.settings_visual_offset_description),
            modifier = Modifier.clickable(role = Role.Button, onClick = viewModel::onVisualOffsetClick),
        ) {
            Text(
                text = formatOffset(state.visualOffset),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Chevron()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PracticeSection(state: SettingsState, viewModel: SettingsViewModel) {
    SettingsSection(title = stringResource(Res.string.settings_section_practice)) {
        SettingsRow(
            icon = Icons.Outlined.Speed,
            title = stringResource(Res.string.settings_tempo_step),
            description = stringResource(Res.string.settings_tempo_step_description),
        ) {
            SingleChoiceSegmentedButtonRow {
                TempoStep.entries.forEachIndexed { index, step ->
                    SegmentedButton(
                        selected = state.tempoStep == step,
                        onClick = { viewModel.onTempoStepChange(step) },
                        shape = SegmentedButtonDefaults.itemShape(index, TempoStep.entries.size),
                        icon = {},
                    ) {
                        Text(step.value.toString())
                    }
                }
            }
        }
        SettingsDivider()
        SettingsRow(
            icon = Icons.Outlined.Timer,
            title = stringResource(Res.string.settings_count_in),
            description = stringResource(Res.string.settings_count_in_description),
        ) {
            OutlinedIconButton(
                onClick = { viewModel.onCountInBarsChange(state.countInBars - 1) },
                enabled = state.countInBars > 0,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(Res.string.settings_count_in_decrease))
            }
            Text(
                text = if (state.countInBars == 0) {
                    stringResource(Res.string.settings_count_in_off)
                } else {
                    pluralStringResource(Res.plurals.settings_count_in_bars, state.countInBars, state.countInBars)
                },
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp),
            )
            OutlinedIconButton(
                onClick = { viewModel.onCountInBarsChange(state.countInBars + 1) },
                enabled = state.countInBars < state.maxCountInBars,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.settings_count_in_increase))
            }
        }
    }
}

@Composable
private fun AboutSection(viewModel: SettingsViewModel) {
    SettingsSection(title = stringResource(Res.string.settings_section_about)) {
        LinkRow(Icons.Outlined.StarOutline, stringResource(Res.string.settings_rate), viewModel::onRateClick)
        SettingsDivider()
        LinkRow(Icons.Outlined.Email, stringResource(Res.string.settings_feedback), viewModel::onFeedbackClick)
        SettingsDivider()
        LinkRow(Icons.Outlined.Code, stringResource(Res.string.settings_source_code), viewModel::onSourceCodeClick)
    }
}

@Composable
private fun DeveloperSection(state: SettingsState, viewModel: SettingsViewModel) {
    if (!state.showCrashSimulationButtons) return
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    SettingsSection(title = stringResource(Res.string.settings_developer)) {
        SettingsRow(
            icon = Icons.Outlined.BugReport,
            title = "Crash simulation",
            modifier = Modifier.clickable(role = Role.Button) { isExpanded = !isExpanded },
        ) {
            ExpandableChevron(isExpanded = isExpanded)
        }
        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = viewModel::onKotlinExceptionClick) {
                    Text("Kotlin exception crash")
                }
                OutlinedButton(onClick = viewModel::onNonFatalClick) {
                    Text("Non-fatal")
                }
            }
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    SettingsRow(
        icon = icon,
        title = title,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Theme.displayValue(): String = when (this) {
    Theme.LIGHT -> Res.string.settings_theme_light
    Theme.DARK -> Res.string.settings_theme_dark
    Theme.SYSTEM -> Res.string.settings_theme_system
    Theme.AUTO -> Res.string.settings_theme_auto
}.let { stringResource(it) }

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

private fun AppLanguage.subtitle(): String? = when (this) {
    AppLanguage.SYSTEM -> null
    AppLanguage.ENGLISH -> "EN"
    AppLanguage.RUSSIAN -> "RU"
}

@Composable
private fun ClickSoundsId.displayValue(): String = when (this) {
    is ClickSoundsId.Builtin -> stringResource(value.nameResource)
    is ClickSoundsId.Database -> stringResource(Res.string.settings_click_sound_custom)
}

private const val APP_NAME = "Click Track"

@Preview
@Composable
fun SettingsScreenPreview() = ClickTrackTheme {
    SettingsScreenView(viewModel = PreviewSettingsViewModel())
}

private class PreviewSettingsViewModel : SettingsViewModel {
    override val state: StateFlow<SettingsState> = MutableStateFlow(
        SettingsState(
            theme = Theme.SYSTEM,
            ignoreAudioFocus = true,
            language = AppLanguage.SYSTEM,
            showCrashSimulationButtons = false,
            versionName = "2.0.0",
            selectedSounds = ClickSoundsId.Builtin(BuiltinClickSounds.CLAVES),
            vibrateOnBeat = true,
            keepScreenOn = true,
            visualOffset = Duration.ZERO,
        ),
    )

    override fun onBackClick() = Unit

    override fun onThemeChange(theme: Theme) = Unit

    override fun onLanguageChange(language: AppLanguage) = Unit

    override fun onIgnoreAudioFocusChange(ignoreAudioFocus: Boolean) = Unit

    override fun onFlashOnBeatChange(flashOnBeat: Boolean) = Unit

    override fun onVibrateOnBeatChange(vibrateOnBeat: Boolean) = Unit

    override fun onKeepScreenOnChange(keepScreenOn: Boolean) = Unit

    override fun onSoundClick() = Unit

    override fun onSoundPreviewToggle() = Unit

    override fun onVisualOffsetClick() = Unit

    override fun onTempoStepChange(tempoStep: TempoStep) = Unit

    override fun onCountInBarsChange(countInBars: Int) = Unit

    override fun onRateClick() = Unit

    override fun onFeedbackClick() = Unit

    override fun onSourceCodeClick() = Unit

    override fun onKotlinExceptionClick() = Unit

    override fun onNonFatalClick() = Unit
}
