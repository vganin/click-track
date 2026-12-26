package com.vsevolodganin.clicktrack.wear

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.wear.ui.AmbientScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ClickTrackScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ClickTracksScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditClickTrackScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditCueScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditLengthScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditTempoScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditTimeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EditTimeSignatureScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.EmptyClickTracksScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ManyBeatsMetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.NoOutputSettingsScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PausedClickTrackScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PlayingClickTrackScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PlayingMetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PlayingPolyrhythmScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PolyrhythmScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ScrolledEditCueScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ScrolledSettingsScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ScrolledSubdivisionScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ScrolledTrainingScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.SettingsScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.SoundsScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.SubdivisionScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.TrainingEndingScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.TrainingScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.TrainingTempoChangeScreenPreview

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun MetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianMetronomeScreen() = MetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingMetronomeScreen() = PlayingMetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargePlayingMetronomeScreen() = PlayingMetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ManyBeatsMetronomeScreen() = ManyBeatsMetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeManyBeatsMetronomeScreen() = ManyBeatsMetronomeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun AmbientMetronomeScreen() = AmbientScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeAmbientMetronomeScreen() = AmbientScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianSettingsScreen() = SettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun NoOutputSettingsScreen() = NoOutputSettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeNoOutputSettingsScreen() = NoOutputSettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PolyrhythmScreen() = PolyrhythmScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargePolyrhythmScreen() = PolyrhythmScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianPolyrhythmScreen() = PolyrhythmScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingPolyrhythmScreen() = PlayingPolyrhythmScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargePlayingPolyrhythmScreen() = PlayingPolyrhythmScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ClickTracksScreen() = ClickTracksScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeClickTracksScreen() = ClickTracksScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianClickTracksScreen() = ClickTracksScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EmptyClickTracksScreen() = EmptyClickTracksScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ClickTrackScreen() = ClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianClickTrackScreen() = ClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PlayingClickTrackScreen() = PlayingClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargePlayingClickTrackScreen() = PlayingClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditClickTrackScreen() = EditClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditCueScreen() = EditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditCueScreen() = EditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditCueScreen() = EditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTempoScreen() = EditTempoScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditTempoScreen() = EditTempoScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditTempoScreen() = EditTempoScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTimeSignatureScreen() = EditTimeSignatureScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditTimeSignatureScreen() = EditTimeSignatureScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditTimeSignatureScreen() = EditTimeSignatureScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditLengthScreen() = EditLengthScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditLengthScreen() = EditLengthScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditLengthScreen() = EditLengthScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun EditTimeScreen() = EditTimeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeEditTimeScreen() = EditTimeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianEditTimeScreen() = EditTimeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun PausedClickTrackScreen() = PausedClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargePausedClickTrackScreen() = PausedClickTrackScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SubdivisionScreen() = SubdivisionScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeSubdivisionScreen() = SubdivisionScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianSubdivisionScreen() = SubdivisionScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun SoundsScreen() = SoundsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeSoundsScreen() = SoundsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianSoundsScreen() = SoundsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledSettingsScreen() = ScrolledSettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeScrolledSettingsScreen() = ScrolledSettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianScrolledSettingsScreen() = ScrolledSettingsScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledEditCueScreen() = ScrolledEditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeScrolledEditCueScreen() = ScrolledEditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianScrolledEditCueScreen() = ScrolledEditCueScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianTrainingScreen() = TrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledTrainingScreen() = ScrolledTrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeScrolledTrainingScreen() = ScrolledTrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianScrolledTrainingScreen() = ScrolledTrainingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingEndingScreen() = TrainingEndingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeTrainingEndingScreen() = TrainingEndingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianTrainingEndingScreen() = TrainingEndingScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun TrainingTempoChangeScreen() = TrainingTempoChangeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeTrainingTempoChangeScreen() = TrainingTempoChangeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND, locale = "ru", fontScale = 1.24f)
@Composable
fun RussianTrainingTempoChangeScreen() = TrainingTempoChangeScreenPreview()

@PreviewTest
@Preview(device = WearDevices.SMALL_ROUND)
@Composable
fun ScrolledSubdivisionScreen() = ScrolledSubdivisionScreenPreview()

@PreviewTest
@Preview(device = WearDevices.LARGE_ROUND)
@Composable
fun LargeScrolledSubdivisionScreen() = ScrolledSubdivisionScreenPreview()
