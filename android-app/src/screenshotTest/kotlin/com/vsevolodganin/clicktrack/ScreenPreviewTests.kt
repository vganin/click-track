package com.vsevolodganin.clicktrack

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.ui.screen.AboutScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.ClickTrackListScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.EditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PlayClickTrackScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.PolyrhythmsScreenPreview
import com.vsevolodganin.clicktrack.ui.screen.SettingsScreenPreview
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
fun TrainingScreen() = TrainingScreenPreview()

private const val DEVICE = "spec:width=400dp,height=800dp,dpi=320"
