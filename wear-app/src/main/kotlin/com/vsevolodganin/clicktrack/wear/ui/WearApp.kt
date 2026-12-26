package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.vsevolodganin.clicktrack.wear.WearMetronome

@Composable
fun WearApp(metronome: WearMetronome, isAmbient: Boolean, onTogglePlay: () -> Unit) {
    val state = metronome.state.collectAsState(initial = null).value

    WearTheme {
        if (state == null) return@WearTheme
        if (isAmbient) {
            AmbientScreen(state)
            return@WearTheme
        }
        AppScaffold {
            val navController = rememberSwipeDismissableNavController()
            SwipeDismissableNavHost(navController, startDestination = METRONOME) {
                composable(METRONOME) {
                    MetronomeScreen(
                        state = state,
                        onTempoChange = metronome::changeTempo,
                        onTap = metronome::tapTempo,
                        onTogglePlay = onTogglePlay,
                        onSettingsClick = { navController.navigate(SETTINGS) },
                    )
                }
                composable(SETTINGS) {
                    SettingsScreen(
                        state = state,
                        onBeatCountChange = metronome::setBeatCount,
                        onSoundChange = metronome::setSoundOn,
                        onVibrationChange = metronome::setVibrationOn,
                    )
                }
            }
        }
    }
}

private const val METRONOME = "metronome"
private const val SETTINGS = "settings"
