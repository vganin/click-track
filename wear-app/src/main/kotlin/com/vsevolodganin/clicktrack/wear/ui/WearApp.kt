package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.vsevolodganin.clicktrack.wear.WearMetronome
import com.vsevolodganin.clicktrack.wear.WearMode

@Composable
fun WearApp(metronome: WearMetronome, isAmbient: Boolean, onTogglePlay: (WearMode) -> Unit) {
    val currentState = metronome.state.collectAsState(initial = null)
    val currentPolyrhythmState = metronome.polyrhythmState.collectAsState(initial = null)

    WearTheme {
        if (isAmbient) {
            val playingPolyrhythm = currentPolyrhythmState.value?.takeIf { it.isPlaying }
            (playingPolyrhythm?.polyrhythm?.bpm ?: currentState.value?.bpm)?.let { AmbientScreen(it) }
            return@WearTheme
        }
        AppScaffold {
            val navController = rememberSwipeDismissableNavController()
            LaunchedEffect(navController) {
                if (metronome.playing.value == WearMode.POLYRHYTHM) navController.navigate(POLYRHYTHM)
            }
            SwipeDismissableNavHost(navController, startDestination = METRONOME) {
                composable(METRONOME) {
                    val state = currentState.value ?: return@composable
                    MetronomeScreen(
                        state = state,
                        onTempoChange = metronome::changeTempo,
                        onTap = metronome::tapTempo,
                        onTogglePlay = { onTogglePlay(WearMode.METRONOME) },
                        onSettingsClick = { navController.navigate(SETTINGS) },
                    )
                }
                composable(SETTINGS) {
                    val state = currentState.value ?: return@composable
                    SettingsScreen(
                        state = state,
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
                        onTogglePlay = { onTogglePlay(WearMode.POLYRHYTHM) },
                    )
                }
            }
        }
    }
}

private const val METRONOME = "metronome"
private const val SETTINGS = "settings"
private const val POLYRHYTHM = "polyrhythm"
