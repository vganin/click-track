package com.vsevolodganin.clicktrack.wear

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.tooling.preview.devices.WearDevices
import com.android.tools.screenshot.PreviewTest
import com.vsevolodganin.clicktrack.wear.ui.AmbientScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.ManyBeatsMetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.MetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.NoOutputSettingsScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PlayingMetronomeScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PlayingPolyrhythmScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.PolyrhythmScreenPreview
import com.vsevolodganin.clicktrack.wear.ui.SettingsScreenPreview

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
