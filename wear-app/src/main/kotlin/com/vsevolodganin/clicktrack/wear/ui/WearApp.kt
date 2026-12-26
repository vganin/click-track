package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.wear.WearMetronome
import com.vsevolodganin.clicktrack.wear.WearMode

@Composable
fun WearApp(metronome: WearMetronome, isAmbient: Boolean, onTogglePlay: (WearMode) -> Unit) {
    val currentState = metronome.state.collectAsState(initial = null)
    val currentClickTracks = metronome.clickTracks.collectAsState(initial = null)
    val currentPolyrhythmState = metronome.polyrhythmState.collectAsState(initial = null)

    WearTheme {
        if (isAmbient) {
            metronome.shownBpm.collectAsState(initial = null).value?.let { AmbientScreen(it) }
            return@WearTheme
        }
        AppScaffold {
            val navController = rememberSwipeDismissableNavController()
            LaunchedEffect(navController) {
                when (val mode = metronome.playing.value) {
                    null, WearMode.Metronome -> Unit
                    WearMode.Polyrhythm -> navController.navigate(POLYRHYTHM)
                    is WearMode.ClickTrack -> navController.navigate(clickTrackRoute(mode.playableId))
                }
            }
            SwipeDismissableNavHost(navController, startDestination = METRONOME) {
                composable(METRONOME) {
                    val state = currentState.value ?: return@composable
                    MetronomeScreen(
                        state = state,
                        onTempoChange = metronome::changeTempo,
                        onTap = metronome::tapTempo,
                        onTogglePlay = { onTogglePlay(WearMode.Metronome) },
                        onSettingsClick = { navController.navigate(SETTINGS) },
                    )
                }
                composable(SETTINGS) {
                    val state = currentState.value ?: return@composable
                    SettingsScreen(
                        state = state,
                        onClickTracksClick = { navController.navigate(CLICK_TRACKS) },
                        onPolyrhythmClick = { navController.navigate(POLYRHYTHM) },
                        onBeatCountChange = metronome::setBeatCount,
                        onSoundChange = metronome::setSoundOn,
                        onVibrationChange = metronome::setVibrationOn,
                    )
                }
                composable(POLYRHYTHM) {
                    val state = currentPolyrhythmState.value ?: return@composable
                    PolyrhythmScreen(
                        state = state,
                        onTempoChange = metronome::changePolyrhythmTempo,
                        onLayer1Change = metronome::changeLayer1,
                        onLayer2Change = metronome::changeLayer2,
                        onTogglePlay = { onTogglePlay(WearMode.Polyrhythm) },
                    )
                }
                composable(CLICK_TRACKS) {
                    val clickTracks = currentClickTracks.value ?: return@composable
                    ClickTracksScreen(
                        clickTracks = clickTracks,
                        onClick = { navController.navigate(clickTrackRoute(it)) },
                    )
                }
                composable("$CLICK_TRACK/{$ID}") { entry ->
                    val id = ClickTrackId.Database(entry.arguments?.getString(ID)?.toLongOrNull() ?: return@composable)
                    val state = remember(id) { metronome.clickTrackState(id) }.collectAsState(initial = null).value ?: return@composable
                    ClickTrackScreen(
                        state = state,
                        onCueSelect = { metronome.startAtCue(id, it) },
                        onTogglePlay = { onTogglePlay(WearMode.ClickTrack(id)) },
                    )
                }
            }
        }
    }
}

private const val METRONOME = "metronome"
private const val SETTINGS = "settings"
private const val POLYRHYTHM = "polyrhythm"
private const val CLICK_TRACKS = "clickTracks"
private const val CLICK_TRACK = "clickTrack"
private const val ID = "id"

private fun clickTrackRoute(id: ClickTrackId.Database) = "$CLICK_TRACK/${id.value}"
