package com.vsevolodganin.clicktrack

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.ui.piece.TimeSignatureEditDialogPreview
import com.vsevolodganin.clicktrack.ui.screen.AboutScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.ClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.EditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.EmptyClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PolyrhythmsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SettingsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.NewSoundEditorPreview
import com.vsevolodganin.clicktrack.ui.screen.SoundEditorPreview
import com.vsevolodganin.clicktrack.ui.screen.SoundLibraryEmptyScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SoundLibraryScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.TrainingScreenPreview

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
@Preview(device = DEVICE)
@Composable
fun EditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun MetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PlayClickTrackScreen() = PlayClickTrackScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun PolyrhythmsScreen() = PolyrhythmsScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SoundLibraryScreen() = SoundLibraryScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SoundLibraryEmptyScreen() = SoundLibraryEmptyScreenPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun SoundEditorScreen() = SoundEditorPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun NewSoundEditorScreen() = NewSoundEditorPreview()

@PreviewTest
@Preview(device = DEVICE)
@Composable
fun TrainingScreen() = TrainingScreenPreview()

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
fun LandscapeEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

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
fun LandscapeSoundLibraryEmptyScreen() = SoundLibraryEmptyScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeSoundEditorScreen() = SoundEditorPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeNewSoundEditorScreen() = NewSoundEditorPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE)
@Composable
fun LandscapeTrainingScreen() = TrainingScreenPreview()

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
fun DarkEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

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
fun DarkSoundLibraryEmptyScreen() = SoundLibraryEmptyScreenPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkSoundEditorScreen() = SoundEditorPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkNewSoundEditorScreen() = NewSoundEditorPreview()

@PreviewTest
@Preview(device = DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkTrainingScreen() = TrainingScreenPreview()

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
fun DarkLandscapeEmptyClickTrackListScreen() = EmptyClickTrackListScreenPreview()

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
fun DarkLandscapeSoundLibraryEmptyScreen() = SoundLibraryEmptyScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeSoundEditorScreen() = SoundEditorPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeNewSoundEditorScreen() = NewSoundEditorPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = LANDSCAPE_DEVICE, uiMode = UI_MODE_NIGHT_YES)
@Composable
fun DarkLandscapeTimeSignatureEditDialog() = TimeSignatureEditDialogPreview()

private const val DEVICE = "spec:width=400dp,height=800dp,dpi=320"

private const val LANDSCAPE_DEVICE = "spec:width=800dp,height=400dp,dpi=320"
