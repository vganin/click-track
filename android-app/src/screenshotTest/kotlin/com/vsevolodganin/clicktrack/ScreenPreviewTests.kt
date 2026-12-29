package com.vsevolodganin.clicktrack

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.export.ExportNotificationPreview
import com.vsevolodganin.clicktrack.player.PlayingNowNotificationPreview
import com.vsevolodganin.clicktrack.player.TempoArtworkPreview
import com.vsevolodganin.clicktrack.player.VampPlayingNowNotificationPreview
import com.vsevolodganin.clicktrack.ui.DrawerPreview
import com.vsevolodganin.clicktrack.ui.DrawerWithoutExportsPreview
import com.vsevolodganin.clicktrack.ui.piece.BeatFlashPreview
import com.vsevolodganin.clicktrack.ui.piece.DeleteConfirmationDialogPreview
import com.vsevolodganin.clicktrack.ui.piece.ExportSheetFailedPreview
import com.vsevolodganin.clicktrack.ui.piece.ExportSheetFinishedPreview
import com.vsevolodganin.clicktrack.ui.piece.ExportSheetInProgressPreview
import com.vsevolodganin.clicktrack.ui.piece.MistakeInFileDialogPreview
import com.vsevolodganin.clicktrack.ui.piece.OpenFileErrorDialogPreview
import com.vsevolodganin.clicktrack.ui.piece.RepeatSheetPreview
import com.vsevolodganin.clicktrack.ui.piece.TimeSignatureEditDialogPreview
import com.vsevolodganin.clicktrack.ui.screen.AboutScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.AddOptionsPreview
import com.vsevolodganin.clicktrack.ui.screen.ClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.EditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.EditCuePreview
import com.vsevolodganin.clicktrack.ui.screen.EmptyClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.GradualTempoEditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.GradualTempoEditCuePreview
import com.vsevolodganin.clicktrack.ui.screen.GradualTempoPlayClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.LongNameEditCuePreview
import com.vsevolodganin.clicktrack.ui.screen.LongNamesEditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.OpenedFileScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackMoreOptionsPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackSectionScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackVampScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PolyrhythmsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.RepeatingEditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SelectingClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SelectingEditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SelectingSoundLibraryScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SettingsScreenOffPreview
import com.vsevolodganin.clicktrack.ui.screen.SettingsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SingleOpenedFileScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SoundLibraryScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.TrainingScreenEndingAfterTimePreview
import com.vsevolodganin.clicktrack.ui.screen.TrainingScreenPreview
import kotlin.time.Duration.Companion.milliseconds

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun AboutScreen() = AboutScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun ClickTrackListScreen() = ClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun EmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun EditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun MetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = SHORT_DEVICE)
@Composable
fun ShortMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = SMALL_DEVICE)
@Composable
fun SmallMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun MediumMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun LargeTextMediumMetronomeScreen() = WithLinearTextScale(1.3f) { MetronomeScreenPreview() }

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = SHORT_DEVICE)
@Composable
fun ShortPlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = SMALL_DEVICE)
@Composable
fun SmallPlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun MediumPlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun LargeTextMediumPlayClickTrackScreen() = WithLinearTextScale(1.3f) { PlayClickTrackScreenPreview() }

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackLastBarScreen() = PlayClickTrackScreenPreview(position = 3200.milliseconds)

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackLastBarScreen() = PlayClickTrackScreenPreview(position = 3200.milliseconds)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackLastBarScreen() = PlayClickTrackScreenPreview(position = 3200.milliseconds)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackLastBarScreen() = PlayClickTrackScreenPreview(position = 3200.milliseconds)

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackCountInScreen() = PlayClickTrackScreenPreview(position = (-1800).milliseconds)

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackCountInScreen() = PlayClickTrackScreenPreview(position = (-1800).milliseconds)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackCountInScreen() = PlayClickTrackScreenPreview(position = (-1800).milliseconds)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackCountInScreen() = PlayClickTrackScreenPreview(position = (-1800).milliseconds)

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun BeatFlashScreen() = BeatFlashPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkBeatFlashScreen() = BeatFlashPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeBeatFlashScreen() = BeatFlashPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeBeatFlashScreen() = BeatFlashPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun MediumPolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = MEDIUM_DEVICE)
@Composable
fun LargeTextMediumPolyrhythmsScreen() = WithLinearTextScale(1.3f) { PolyrhythmsScreenPreview() }

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = FULL_SETTINGS_DEVICE)
@Composable
fun FullSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = FULL_SETTINGS_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkFullSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = NARROW_SETTINGS_DEVICE)
@Composable
fun NarrowSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = NARROW_SETTINGS_DEVICE, locale = "ru")
@Composable
fun RussianNarrowSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = FULL_SETTINGS_DEVICE)
@Composable
fun ScreenOffSettingsScreen() = SettingsScreenOffPreview()

@PreviewTest
@Preview(device = LANDSCAPE_FULL_SETTINGS_DEVICE)
@Composable
fun LandscapeScreenOffSettingsScreen() = SettingsScreenOffPreview()

@PreviewTest
@Preview(device = FULL_SETTINGS_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkScreenOffSettingsScreen() = SettingsScreenOffPreview()

@PreviewTest
@Preview(device = LANDSCAPE_FULL_SETTINGS_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeScreenOffSettingsScreen() = SettingsScreenOffPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SoundLibraryScreen() = SoundLibraryScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun TrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun TrainingScreenEndingAfterTime() = TrainingScreenEndingAfterTimePreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun TimeSignatureEditDialog() = TimeSignatureEditDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeAboutScreen() = AboutScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeClickTrackListScreen() = ClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeEditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSoundLibraryScreen() = SoundLibraryScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeTrainingScreenEndingAfterTime() = TrainingScreenEndingAfterTimePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeTimeSignatureEditDialog() = TimeSignatureEditDialogPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkAboutScreen() = AboutScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkClickTrackListScreen() = ClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkEditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSoundLibraryScreen() = SoundLibraryScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkTrainingScreenEndingAfterTime() = TrainingScreenEndingAfterTimePreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkTimeSignatureEditDialog() = TimeSignatureEditDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeAboutScreen() = AboutScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeClickTrackListScreen() = ClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeEditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSoundLibraryScreen() = SoundLibraryScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeTrainingScreenEndingAfterTime() = TrainingScreenEndingAfterTimePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeTimeSignatureEditDialog() = TimeSignatureEditDialogPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun EditCueScreen() = EditCuePreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkEditCueScreen() = EditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeEditCueScreen() = EditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeEditCueScreen() = EditCuePreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun GradualTempoPlayClickTrackScreen() = GradualTempoPlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkGradualTempoPlayClickTrackScreen() = GradualTempoPlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeGradualTempoPlayClickTrackScreen() = GradualTempoPlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeGradualTempoPlayClickTrackScreen() = GradualTempoPlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = SMALL_DEVICE, locale = "ru")
@Composable
fun RussianSmallGradualTempoPlayClickTrackScreen() = GradualTempoPlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun GradualTempoEditClickTrackScreen() = GradualTempoEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkGradualTempoEditClickTrackScreen() = GradualTempoEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeGradualTempoEditClickTrackScreen() = GradualTempoEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeGradualTempoEditClickTrackScreen() = GradualTempoEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun GradualTempoEditCueScreen() = GradualTempoEditCuePreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkGradualTempoEditCueScreen() = GradualTempoEditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeGradualTempoEditCueScreen() = GradualTempoEditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeGradualTempoEditCueScreen() = GradualTempoEditCuePreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayingNowNotification() = PlayingNowNotificationPreview()

@PreviewTest
@Preview
@Composable
fun TempoArtwork() = TempoArtworkPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun VampPlayingNowNotification() = VampPlayingNowNotificationPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun ExportNotification() = ExportNotificationPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkExportNotification() = ExportNotificationPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SelectingClickTrackListScreen() = SelectingClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSelectingClickTrackListScreen() = SelectingClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSelectingClickTrackListScreen() = SelectingClickTrackListScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSelectingClickTrackListScreen() = SelectingClickTrackListScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SelectingEditClickTrackScreen() = SelectingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSelectingEditClickTrackScreen() = SelectingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSelectingEditClickTrackScreen() = SelectingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSelectingEditClickTrackScreen() = SelectingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun Drawer() = DrawerPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkDrawer() = DrawerPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeDrawer() = DrawerPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeDrawer() = DrawerPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun DrawerWithoutExports() = DrawerWithoutExportsPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkDrawerWithoutExports() = DrawerWithoutExportsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeDrawerWithoutExports() = DrawerWithoutExportsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeDrawerWithoutExports() = DrawerWithoutExportsPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SelectingSoundLibraryScreen() = SelectingSoundLibraryScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSelectingSoundLibraryScreen() = SelectingSoundLibraryScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSelectingSoundLibraryScreen() = SelectingSoundLibraryScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSelectingSoundLibraryScreen() = SelectingSoundLibraryScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun DeleteConfirmationDialog() = DeleteConfirmationDialogPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkDeleteConfirmationDialog() = DeleteConfirmationDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeDeleteConfirmationDialog() = DeleteConfirmationDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeDeleteConfirmationDialog() = DeleteConfirmationDialogPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun LongNamesEditClickTrackScreen() = LongNamesEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLongNamesEditClickTrackScreen() = LongNamesEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeLongNamesEditClickTrackScreen() = LongNamesEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeLongNamesEditClickTrackScreen() = LongNamesEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun LongNameEditCueScreen() = LongNameEditCuePreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLongNameEditCueScreen() = LongNameEditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeLongNameEditCueScreen() = LongNameEditCuePreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeLongNameEditCueScreen() = LongNameEditCuePreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackSectionScreen() = PlayClickTrackSectionScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackSectionScreen() = PlayClickTrackSectionScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackSectionScreen() = PlayClickTrackSectionScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackSectionScreen() = PlayClickTrackSectionScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun RepeatSheet() = RepeatSheetPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkRepeatSheet() = RepeatSheetPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeRepeatSheet() = RepeatSheetPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeRepeatSheet() = RepeatSheetPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun RepeatSheetOff() = RepeatSheetPreview(section = null)

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkRepeatSheetOff() = RepeatSheetPreview(section = null)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeRepeatSheetOff() = RepeatSheetPreview(section = null)

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeRepeatSheetOff() = RepeatSheetPreview(section = null)

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackVampScreen() = PlayClickTrackVampScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackVampScreen() = PlayClickTrackVampScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackVampScreen() = PlayClickTrackVampScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackVampScreen() = PlayClickTrackVampScreenPreview()

@PreviewTest
@Preview(device = SMALL_DEVICE, locale = "ru")
@Composable
fun RussianSmallPlayClickTrackVampScreen() = PlayClickTrackVampScreenPreview()

private const val NARROW_SETTINGS_DEVICE = "spec:width=360dp,height=1500dp,dpi=320"
private const val FULL_SETTINGS_DEVICE = "spec:width=400dp,height=1500dp,dpi=320"
private const val LANDSCAPE_FULL_SETTINGS_DEVICE = "spec:width=1100dp,height=1000dp,dpi=320"
private const val DEVICE = "spec:width=400dp,height=800dp,dpi=320"
private const val SHORT_DEVICE = "spec:width=375dp,height=647dp,dpi=320"
private const val SMALL_DEVICE = "spec:width=360dp,height=592dp,dpi=320"
private const val MEDIUM_DEVICE = "spec:width=393dp,height=759dp,dpi=320"

private const val LANDSCAPE_DEVICE = "spec:width=800dp,height=400dp,dpi=320"

@Composable
private fun WithLinearTextScale(scale: Float, content: @Composable () -> Unit) {
    val density = Density(density = LocalDensity.current.density, fontScale = scale)
    CompositionLocalProvider(LocalDensity provides density, content = content)
}

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun ExportSheetInProgress() = ExportSheetInProgressPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkExportSheetInProgress() = ExportSheetInProgressPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeExportSheetInProgress() = ExportSheetInProgressPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeExportSheetInProgress() = ExportSheetInProgressPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun ExportSheetFinished() = ExportSheetFinishedPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkExportSheetFinished() = ExportSheetFinishedPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeExportSheetFinished() = ExportSheetFinishedPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeExportSheetFinished() = ExportSheetFinishedPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun ExportSheetFailed() = ExportSheetFailedPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkExportSheetFailed() = ExportSheetFailedPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeExportSheetFailed() = ExportSheetFailedPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeExportSheetFailed() = ExportSheetFailedPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun AddOptions() = AddOptionsPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkAddOptions() = AddOptionsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeAddOptions() = AddOptionsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeAddOptions() = AddOptionsPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackMoreOptions() = PlayClickTrackMoreOptionsPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkPlayClickTrackMoreOptions() = PlayClickTrackMoreOptionsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapePlayClickTrackMoreOptions() = PlayClickTrackMoreOptionsPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapePlayClickTrackMoreOptions() = PlayClickTrackMoreOptionsPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun OpenedFileScreen() = OpenedFileScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkOpenedFileScreen() = OpenedFileScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeOpenedFileScreen() = OpenedFileScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeOpenedFileScreen() = OpenedFileScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SingleOpenedFileScreen() = SingleOpenedFileScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSingleOpenedFileScreen() = SingleOpenedFileScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSingleOpenedFileScreen() = SingleOpenedFileScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSingleOpenedFileScreen() = SingleOpenedFileScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun OpenFileErrorDialog() = OpenFileErrorDialogPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkOpenFileErrorDialog() = OpenFileErrorDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeOpenFileErrorDialog() = OpenFileErrorDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeOpenFileErrorDialog() = OpenFileErrorDialogPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun MistakeInFileDialog() = MistakeInFileDialogPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkMistakeInFileDialog() = MistakeInFileDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeMistakeInFileDialog() = MistakeInFileDialogPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeMistakeInFileDialog() = MistakeInFileDialogPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun RepeatingEditClickTrackScreen() = RepeatingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkRepeatingEditClickTrackScreen() = RepeatingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeRepeatingEditClickTrackScreen() = RepeatingEditClickTrackScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeRepeatingEditClickTrackScreen() = RepeatingEditClickTrackScreenPreview()
