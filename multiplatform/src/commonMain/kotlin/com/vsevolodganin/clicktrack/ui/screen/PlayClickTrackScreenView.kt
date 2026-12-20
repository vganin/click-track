package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_cue_count
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_ok
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.play_click_track_bar
import clicktrack.multiplatform.generated.resources.play_click_track_bar_count
import clicktrack.multiplatform.generated.resources.play_click_track_cue
import clicktrack.multiplatform.generated.resources.play_click_track_cue_of
import clicktrack.multiplatform.generated.resources.play_click_track_delete
import clicktrack.multiplatform.generated.resources.play_click_track_delete_confirmation
import clicktrack.multiplatform.generated.resources.play_click_track_edit
import clicktrack.multiplatform.generated.resources.play_click_track_end_of_track
import clicktrack.multiplatform.generated.resources.play_click_track_export_to_audio_file
import clicktrack.multiplatform.generated.resources.play_click_track_loop
import clicktrack.multiplatform.generated.resources.play_click_track_loops_to_start
import clicktrack.multiplatform.generated.resources.play_click_track_more
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_pause
import clicktrack.multiplatform.generated.resources.play_click_track_play
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.play_click_track_seek
import clicktrack.multiplatform.generated.resources.play_click_track_started_export
import clicktrack.multiplatform.generated.resources.play_click_track_stop
import clicktrack.multiplatform.generated.resources.play_click_track_tap_to_seek
import clicktrack.multiplatform.generated.resources.play_click_track_tempo_map
import clicktrack.multiplatform.generated.resources.play_click_track_time_left
import clicktrack.multiplatform.generated.resources.play_click_track_up_next
import clicktrack.multiplatform.generated.resources.play_click_track_up_next_in
import com.vsevolodganin.clicktrack.list.ClickTrackSummary
import com.vsevolodganin.clicktrack.list.summary
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.model.fittedTo
import com.vsevolodganin.clicktrack.play.CuePosition
import com.vsevolodganin.clicktrack.play.PlayClickTrackState
import com.vsevolodganin.clicktrack.play.PlayClickTrackViewModel
import com.vsevolodganin.clicktrack.play.cueFractionAt
import com.vsevolodganin.clicktrack.play.cuePositionAt
import com.vsevolodganin.clicktrack.play.isPaused
import com.vsevolodganin.clicktrack.play.isPlaying
import com.vsevolodganin.clicktrack.ui.piece.BeatDots
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.PlayPauseIcon
import com.vsevolodganin.clicktrack.ui.piece.SectionLabel
import com.vsevolodganin.clicktrack.ui.piece.TempoMap
import com.vsevolodganin.clicktrack.ui.piece.rememberLivePlayPosition
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlayClickTrackScreenView(viewModel: PlayClickTrackViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = { TopBar(viewModel, state ?: return@Scaffold, snackbarHostState) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            state = state ?: return@Scaffold,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        )
    }
}

@Composable
private fun Content(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, modifier: Modifier) {
    val clickTrack = state.clickTrack.value
    val summary = remember(clickTrack) { clickTrack.summary() }
    val livePosition = rememberLivePlayPosition(state.playProgress)
    val cuePosition by remember(summary, livePosition) {
        derivedStateOf { summary.cuePositionAt(livePosition.value) }
    }
    val playback = PlaybackInfo(clickTrack, summary, livePosition, cuePosition)

    BoxWithConstraints(modifier = modifier) {
        if (maxWidth > maxHeight && maxWidth >= LANDSCAPE_MIN_WIDTH) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
            ) {
                CueCard(playback, isCompact = true, modifier = Modifier.weight(1f).fillMaxHeight())
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    UpNext(playback)
                    TempoMapSection(playback, viewModel::onSeek)
                    Transport(viewModel, state)
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            ) {
                val contentModifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH)
                CueCard(playback, isCompact = false, modifier = contentModifier)
                Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = contentModifier.weight(1f)) {
                    UpNext(playback)
                    TempoMapSection(playback, viewModel::onSeek)
                }
                Transport(viewModel, state, modifier = contentModifier)
            }
        }
    }
}

private class PlaybackInfo(
    val clickTrack: ClickTrack,
    val summary: ClickTrackSummary,
    val livePosition: State<Duration?>,
    cuePosition: CuePosition?,
) {
    val position: CuePosition? = cuePosition
    val cueIndex: Int = cuePosition?.cueIndex ?: 0
    val cue: Cue? = clickTrack.cues.getOrNull(cueIndex)
    val isPlaying: Boolean get() = livePosition.value != null
}

@Composable
private fun CueCard(playback: PlaybackInfo, isCompact: Boolean, modifier: Modifier = Modifier) {
    val cue = playback.cue ?: return
    val position = playback.position
    val segment = playback.summary.segments.getOrNull(playback.cueIndex) ?: return

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 16.dp, Alignment.CenterVertically),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = if (isCompact) 16.dp else 20.dp),
        ) {
            SectionLabel(
                text = stringResource(Res.string.play_click_track_cue_of, playback.cueIndex + 1, playback.summary.cueCount),
            )
            val cueName = cue.name
            if (!cueName.isNullOrBlank()) {
                Text(
                    text = cueName,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = segment.bpm.value.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (isCompact) 72.sp else 96.sp,
                        lineHeight = if (isCompact) 72.sp else 96.sp,
                    ),
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = stringResource(Res.string.metronome_bpm_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .alignByBaseline()
                        .weight(1f),
                )
                Text(
                    text = cue.timeSignature.label(),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            BeatDots(
                accents = (cue.accents ?: emptyList()).fittedTo(cue.timeSignature.noteCount),
                activeBeat = position?.beat,
                dotSize = 18.dp,
                modifier = Modifier.padding(vertical = 4.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                                append(stringResource(Res.string.play_click_track_bar, position?.bar ?: 1))
                            }
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                append(" ")
                                append(stringResource(Res.string.play_click_track_bar_count, position?.barCount ?: 1))
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (playback.isPlaying && position != null) {
                        Text(
                            text = stringResource(Res.string.play_click_track_time_left, position.secondsLeftInCue.seconds.clock()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { playback.livePosition.value?.let(playback.summary::cueFractionAt) ?: 0f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun UpNext(playback: PlaybackInfo) {
    val nextIndex = playback.cueIndex + 1
    val nextCue = playback.clickTrack.cues.getOrNull(nextIndex)
    val loopsToStart = nextCue == null && playback.clickTrack.loop
    val position = playback.position
    val hint = if (playback.isPlaying && position != null && (nextCue != null || loopsToStart)) {
        stringResource(Res.string.play_click_track_up_next_in, position.secondsLeftInCue.seconds.clock())
    } else {
        null
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(text = stringResource(Res.string.play_click_track_up_next), hint = hint)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Text(
                text = when {
                    nextCue != null -> nextCue.name?.takeIf { it.isNotBlank() }
                        ?: stringResource(Res.string.play_click_track_cue, nextIndex + 1)
                    loopsToStart -> stringResource(Res.string.play_click_track_loops_to_start)
                    else -> stringResource(Res.string.play_click_track_end_of_track)
                },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val nextSegment = playback.summary.segments.getOrNull(if (loopsToStart) 0 else nextIndex)
            if (nextSegment != null && (nextCue != null || loopsToStart)) {
                Text(
                    text = "${nextSegment.bpm.value} ${stringResource(
                        Res.string.metronome_bpm_label,
                    )} · ${nextSegment.timeSignature.label()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.TempoMapSection(playback: PlaybackInfo, onSeek: (Double) -> Unit) {
    val summary = playback.summary
    val elapsedSeconds = playback.position?.elapsedSeconds ?: 0L
    val currentOnSeek by rememberUpdatedState(onSeek)
    val seekDescription = stringResource(Res.string.play_click_track_seek)
    val playheadColor = MaterialTheme.colorScheme.onSurface
    val playedFraction = { playback.livePosition.value?.let(summary::progressFractionAt) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
        SectionLabel(
            text = stringResource(Res.string.play_click_track_tempo_map),
            hint = "${elapsedSeconds.seconds.clock()} / ${summary.duration.clock()} · ${stringResource(
                Res.string.play_click_track_tap_to_seek,
            )}",
        )
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            TempoMap(
                segments = summary.tempoMapSegments,
                playedFraction = playedFraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp, max = TEMPO_MAP_MAX_HEIGHT)
                    .fillMaxHeight()
                    .drawWithContent {
                        drawContent()
                        val fraction = playedFraction() ?: return@drawWithContent
                        val x = size.width * fraction
                        drawLine(
                            color = playheadColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            currentOnSeek((offset.x / size.width).toDouble())
                        }
                    }
                    .semantics {
                        contentDescription = seekDescription
                        progressBarRangeInfo = ProgressBarRangeInfo(playedFraction() ?: 0f, 0f..1f)
                        setProgress { value ->
                            currentOnSeek(value.toDouble())
                            true
                        }
                    },
            )
        }
    }
}

@Composable
private fun Transport(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, modifier: Modifier = Modifier) {
    val isPlaying = state.isPlaying
    val isRunning = isPlaying && !state.isPaused

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        FilledTonalIconButton(
            onClick = viewModel::onStopClick,
            enabled = isPlaying,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(imageVector = Icons.Default.Stop, contentDescription = stringResource(Res.string.play_click_track_stop))
        }
        IconButton(
            onClick = viewModel::onPreviousCueClick,
            enabled = isPlaying,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = stringResource(Res.string.play_click_track_previous_cue),
                modifier = Modifier.size(32.dp),
            )
        }
        val playPauseDescription = stringResource(if (isRunning) Res.string.play_click_track_pause else Res.string.play_click_track_play)
        FilledIconButton(
            onClick = viewModel::onTogglePlayPause,
            shape = CircleShape,
            modifier = Modifier
                .size(80.dp)
                .semantics { contentDescription = playPauseDescription },
        ) {
            Box(modifier = Modifier.scale(1.6f)) {
                PlayPauseIcon(isPlaying = isRunning)
            }
        }
        IconButton(
            onClick = viewModel::onNextCueClick,
            enabled = isPlaying,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = stringResource(Res.string.play_click_track_next_cue),
                modifier = Modifier.size(32.dp),
            )
        }
        FilledTonalIconToggleButton(
            checked = state.clickTrack.value.loop,
            onCheckedChange = { viewModel.onToggleLoop() },
            colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkedContainerColor = MaterialTheme.colorScheme.primary,
                checkedContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(imageVector = Icons.Default.Repeat, contentDescription = stringResource(Res.string.play_click_track_loop))
        }
    }
}

@Composable
private fun TopBar(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, snackbarHostState: SnackbarHostState) {
    val clickTrack = state.clickTrack.value
    val summary = remember(clickTrack) { clickTrack.summary() }

    DarkTopAppBarWithBack(
        onBackClick = viewModel::onBackClick,
        title = {
            Column {
                Text(text = clickTrack.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${pluralStringResource(Res.plurals.click_track_list_cue_count, summary.cueCount, summary.cueCount)} · " +
                        summary.duration.clock(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = {
            var editEnabled by remember { mutableStateOf(true) }
            IconButton(
                onClick = {
                    viewModel.onEditClick()
                    editEnabled = false
                },
                enabled = editEnabled,
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = stringResource(Res.string.play_click_track_edit))
            }

            OverflowMenu(viewModel, state, snackbarHostState)
        },
    )
}

@Composable
private fun OverflowMenu(viewModel: PlayClickTrackViewModel, state: PlayClickTrackState, snackbarHostState: SnackbarHostState) {
    val coroutineScope = rememberCoroutineScope()
    var showDropdown by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    IconButton(onClick = { showDropdown = !showDropdown }) {
        Icon(imageVector = Icons.Default.MoreVert, contentDescription = stringResource(Res.string.play_click_track_more))
    }

    DropdownMenu(expanded = showDropdown, onDismissRequest = { showDropdown = false }) {
        val startedExportMessage = stringResource(Res.string.play_click_track_started_export, state.clickTrack.value.name)
        val cancelActionLabel = stringResource(Res.string.general_cancel)

        DropdownMenuItem(
            onClick = {
                viewModel.onExportClick()
                showDropdown = false
                coroutineScope.launch {
                    val snackbarResult = snackbarHostState.showSnackbar(
                        message = startedExportMessage,
                        duration = SnackbarDuration.Short,
                        actionLabel = cancelActionLabel,
                    )
                    if (snackbarResult == SnackbarResult.ActionPerformed) {
                        viewModel.onCancelExportClick()
                    }
                }
            },
            leadingIcon = { Icon(imageVector = Icons.Outlined.AudioFile, contentDescription = null) },
            text = { Text(stringResource(Res.string.play_click_track_export_to_audio_file)) },
        )
        DropdownMenuItem(
            onClick = {
                showDropdown = false
                showDeleteConfirmation = true
            },
            leadingIcon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null) },
            text = { Text(stringResource(Res.string.play_click_track_delete)) },
        )
    }

    if (showDeleteConfirmation) {
        val dismiss: () -> Unit = remember { { showDeleteConfirmation = false } }
        AlertDialog(
            onDismissRequest = dismiss,
            text = { Text(text = stringResource(Res.string.play_click_track_delete_confirmation)) },
            confirmButton = {
                TextButton(onClick = viewModel::onRemoveClick) {
                    Text(text = stringResource(Res.string.general_ok).uppercase())
                }
            },
            dismissButton = {
                TextButton(onClick = dismiss) {
                    Text(text = stringResource(Res.string.general_cancel).uppercase())
                }
            },
        )
    }
}

private fun Duration.clock(): String = toComponents { hours, minutes, seconds, _ ->
    val paddedSeconds = seconds.toString().padStart(2, '0')
    if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$paddedSeconds" else "$minutes:$paddedSeconds"
}

private fun TimeSignature.label(): String = "$noteCount/$noteValue"

private val LANDSCAPE_MIN_WIDTH = 560.dp
private val CONTENT_MAX_WIDTH = 640.dp
private val TEMPO_MAP_MAX_HEIGHT = 220.dp

private val PREVIEW_PLAY_CLICK_TRACK = ClickTrackWithDatabaseId(
    id = ClickTrackId.Database(1),
    value = ClickTrack(
        name = "Into the Fire",
        cues = listOf(
            Cue(name = "Intro", bpm = 92.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(4)),
            Cue(name = "Verse", bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(8)),
            Cue(name = "Pre-chorus", bpm = 120.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(4)),
            Cue(name = "Chorus", bpm = 132.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(8)),
            Cue(name = "Bridge", bpm = 96.bpm, timeSignature = TimeSignature(6, 8), duration = CueDuration.Measures(4)),
            Cue(name = "Outro", bpm = 140.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(8)),
        ),
        loop = false,
    ),
)

@Preview
@Composable
fun PlayClickTrackScreenPreview() = ClickTrackTheme {
    PlayClickTrackScreenView(
        viewModel = object : PlayClickTrackViewModel {
            override val state: StateFlow<PlayClickTrackState?> = MutableStateFlow(
                PlayClickTrackState(
                    clickTrack = PREVIEW_PLAY_CLICK_TRACK,
                    playProgress = PlayProgress(
                        position = 19.7.seconds,
                        isPaused = true,
                    ),
                ),
            )

            override fun onBackClick() = Unit

            override fun onTogglePlayPause() = Unit

            override fun onStopClick() = Unit

            override fun onPreviousCueClick() = Unit

            override fun onNextCueClick() = Unit

            override fun onSeek(progress: Double) = Unit

            override fun onToggleLoop() = Unit

            override fun onEditClick() = Unit

            override fun onRemoveClick() = Unit

            override fun onExportClick() = Unit

            override fun onCancelExportClick() = Unit
        },
    )
}
