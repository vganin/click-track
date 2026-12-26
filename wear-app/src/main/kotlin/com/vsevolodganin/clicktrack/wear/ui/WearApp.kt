package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.vsevolodganin.clicktrack.edit.CueLengthConverter
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.wear.ClickTrackEditor
import com.vsevolodganin.clicktrack.wear.CueValue
import com.vsevolodganin.clicktrack.wear.R
import com.vsevolodganin.clicktrack.wear.TrainingValue
import com.vsevolodganin.clicktrack.wear.WearMetronome
import com.vsevolodganin.clicktrack.wear.WearMode
import com.vsevolodganin.clicktrack.wear.WearTraining
import com.vsevolodganin.clicktrack.wear.changed
import com.vsevolodganin.clicktrack.wear.withNextLengthUnit
import com.vsevolodganin.clicktrack.wear.withNextNoteValue
import kotlinx.coroutines.launch

@Composable
fun WearApp(
    metronome: WearMetronome,
    editor: ClickTrackEditor,
    training: WearTraining,
    isAmbient: Boolean,
    onTogglePlay: (WearMode) -> Unit,
) {
    val currentState = metronome.state.collectAsState(initial = null)
    val currentClickTracks = metronome.clickTracks.collectAsState(initial = null)
    val currentPolyrhythmState = metronome.polyrhythmState.collectAsState(initial = null)
    val currentTrainingState = training.state.collectAsState(initial = null)

    WearTheme {
        val navController = rememberSwipeDismissableNavController()
        var isPlayingModeShown by remember { mutableStateOf(false) }
        if (isAmbient) {
            metronome.shownBpm.collectAsState(initial = null).value?.let { AmbientScreen(it) }
            return@WearTheme
        }
        AppScaffold {
            val scope = rememberCoroutineScope()

            @Composable
            fun clickTrackOrLeave(id: ClickTrackId.Database): ClickTrack? {
                val clickTrack = currentClickTracks.value?.firstOrNull { it.id == id }?.value
                var wasShown by remember { mutableStateOf(false) }
                LaunchedEffect(clickTrack == null) {
                    if (clickTrack == null && wasShown) navController.popBackStack(CLICK_TRACKS, inclusive = false)
                    if (clickTrack != null) wasShown = true
                }
                return clickTrack
            }

            LaunchedEffect(navController) {
                if (isPlayingModeShown) return@LaunchedEffect
                isPlayingModeShown = true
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
                        onTrainingClick = { navController.navigate(TRAINING) },
                        onBeatCountChange = metronome::setBeatCount,
                        onSubdivisionClick = { navController.navigate(SUBDIVISION) },
                        onSoundsClick = { navController.navigate(SOUNDS) },
                        onSoundChange = metronome::setSoundOn,
                        onVibrationChange = metronome::setVibrationOn,
                    )
                }
                composable(SUBDIVISION) {
                    val state = currentState.value ?: return@composable
                    SubdivisionScreen(
                        pattern = state.pattern,
                        timeSignature = state.timeSignature,
                        onSelect = {
                            metronome.setPattern(it)
                            navController.popBackStack()
                        },
                    )
                }
                composable(SOUNDS) {
                    val state = currentState.value ?: return@composable
                    val playing = metronome.playing.collectAsState().value
                    SoundsScreen(
                        selectedId = state.soundsId,
                        isPlaying = playing != null,
                        canListen = state.isSoundOn && state.hasAudioOutput,
                        onSelect = metronome::selectSounds,
                        onListenToggle = { onTogglePlay(playing ?: WearMode.Metronome) },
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
                composable(TRAINING) {
                    val state = currentTrainingState.value ?: return@composable
                    TrainingScreen(
                        state = state,
                        onValueClick = { navController.navigate("$TRAINING_VALUE/${it.name}") },
                        onCreate = {
                            scope.launch {
                                val id = training.createClickTrack()
                                navController.navigate(clickTrackRoute(id)) { popUpTo(TRAINING) { inclusive = true } }
                            }
                        },
                    )
                }
                composable("$TRAINING_VALUE/{$VALUE}") { entry ->
                    val state = currentTrainingState.value ?: return@composable
                    val value = TrainingValue.valueOf(entry.arguments?.getString(VALUE) ?: return@composable)
                    TrainingValueScreen(
                        settings = state.settings,
                        value = value,
                        onChange = { training.change(value, it) },
                        onModeClick = { training.switchMode(value) },
                    )
                }
                composable(CLICK_TRACKS) {
                    val clickTracks = currentClickTracks.value ?: return@composable
                    ClickTracksScreen(
                        clickTracks = clickTracks,
                        onClick = { navController.navigate(clickTrackRoute(it)) },
                        onNewClick = { scope.launch { navController.navigate(editRoute(editor.create())) } },
                    )
                }
                composable("$CLICK_TRACK/{$ID}") { entry ->
                    val id = entry.clickTrackId ?: return@composable
                    val state = remember(id) { metronome.clickTrackState(id) }.collectAsState(initial = null).value ?: return@composable
                    ClickTrackScreen(
                        state = state,
                        onCueSelect = { metronome.startAtCue(id, it) },
                        onTogglePlay = { onTogglePlay(WearMode.ClickTrack(id)) },
                        onEditClick = { navController.navigate(editRoute(id)) },
                    )
                }
                composable("$EDIT/{$ID}") { entry ->
                    val id = entry.clickTrackId ?: return@composable
                    val clickTrack = clickTrackOrLeave(id) ?: return@composable
                    EditClickTrackScreen(
                        clickTrack = clickTrack,
                        onNameClick = rememberTextInput(stringResource(R.string.wear_name)) { name ->
                            if (name.isNotEmpty()) editor.edit(id) { it.copy(name = name) }
                        },
                        onLoopChange = { isLooped -> editor.edit(id) { it.copy(loop = isLooped) } },
                        onCueClick = { navController.navigate("$EDIT_CUE/${id.value}/$it") },
                        onCueAdd = { editor.addCue(id) },
                        onDelete = {
                            navController.popBackStack(CLICK_TRACKS, inclusive = false)
                            editor.remove(id)
                        },
                    )
                }
                composable("$EDIT_CUE/{$ID}/{$CUE}") { entry ->
                    val id = entry.clickTrackId ?: return@composable
                    val index = entry.cueIndex
                    val clickTrack = clickTrackOrLeave(id) ?: return@composable
                    EditCueScreen(
                        clickTrack = clickTrack,
                        index = index,
                        onNameClick = rememberTextInput(stringResource(R.string.wear_name)) { name ->
                            editor.editCue(id, index) { it.copy(name = name.ifEmpty { null }) }
                        },
                        onValueClick = { navController.navigate("$EDIT_VALUE/${id.value}/$index/${it.name}") },
                        onSubdivisionClick = { navController.navigate("$EDIT_SUBDIVISION/${id.value}/$index") },
                        onMove = { to ->
                            editor.moveCue(id, index, to)
                            navController.popBackStack()
                        },
                        onDuplicate = {
                            editor.duplicateCue(id, index)
                            navController.popBackStack()
                        },
                        onDelete = {
                            editor.removeCue(id, index)
                            navController.popBackStack()
                        },
                    )
                }
                composable("$EDIT_SUBDIVISION/{$ID}/{$CUE}") { entry ->
                    val id = entry.clickTrackId ?: return@composable
                    val index = entry.cueIndex
                    val cue = clickTrackOrLeave(id)?.cues?.getOrNull(index) ?: return@composable
                    SubdivisionScreen(
                        pattern = cue.pattern,
                        timeSignature = cue.timeSignature,
                        onSelect = { pattern ->
                            editor.editCue(id, index) { it.copy(pattern = pattern) }
                            navController.popBackStack()
                        },
                    )
                }
                composable("$EDIT_VALUE/{$ID}/{$CUE}/{$VALUE}") { entry ->
                    val id = entry.clickTrackId ?: return@composable
                    val index = entry.cueIndex
                    val value = CueValue.valueOf(entry.arguments?.getString(VALUE) ?: return@composable)
                    val cue = clickTrackOrLeave(id)?.cues?.getOrNull(index) ?: return@composable
                    val lengthConverter = remember { CueLengthConverter() }
                    EditValueScreen(
                        cue = cue,
                        value = value,
                        onChange = { difference -> editor.editCue(id, index) { it.changed(value, difference) } },
                        onModeClick = {
                            when (value) {
                                CueValue.TEMPO -> editor.tapTempo(id, index)
                                CueValue.TIME_SIGNATURE -> editor.editCue(id, index, Cue::withNextNoteValue)
                                CueValue.LENGTH -> editor.editCue(id, index) { it.withNextLengthUnit(lengthConverter) }
                            }
                        },
                    )
                }
            }
        }
    }
}

private const val METRONOME = "metronome"
private const val SETTINGS = "settings"
private const val SUBDIVISION = "subdivision"
private const val SOUNDS = "sounds"
private const val POLYRHYTHM = "polyrhythm"
private const val TRAINING = "training"
private const val TRAINING_VALUE = "trainingValue"
private const val CLICK_TRACKS = "clickTracks"
private const val CLICK_TRACK = "clickTrack"
private const val EDIT = "edit"
private const val EDIT_CUE = "editCue"
private const val EDIT_SUBDIVISION = "editSubdivision"
private const val EDIT_VALUE = "editValue"
private const val ID = "id"
private const val CUE = "cue"
private const val VALUE = "value"

private val NavBackStackEntry.clickTrackId: ClickTrackId.Database?
    get() = arguments?.getString(ID)?.toLongOrNull()?.let(ClickTrackId::Database)

private val NavBackStackEntry.cueIndex: Int
    get() = arguments?.getString(CUE)?.toIntOrNull() ?: -1

private fun clickTrackRoute(id: ClickTrackId.Database) = "$CLICK_TRACK/${id.value}"

private fun editRoute(id: ClickTrackId.Database) = "$EDIT/${id.value}"
