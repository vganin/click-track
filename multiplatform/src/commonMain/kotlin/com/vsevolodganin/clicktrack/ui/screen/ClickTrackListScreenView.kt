package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledIconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_add
import clicktrack.multiplatform.generated.resources.click_track_list_bpm
import clicktrack.multiplatform.generated.resources.click_track_list_bpm_range
import clicktrack.multiplatform.generated.resources.click_track_list_cue_count
import clicktrack.multiplatform.generated.resources.click_track_list_delete
import clicktrack.multiplatform.generated.resources.click_track_list_deleted
import clicktrack.multiplatform.generated.resources.click_track_list_duplicate
import clicktrack.multiplatform.generated.resources.click_track_list_edit
import clicktrack.multiplatform.generated.resources.click_track_list_empty_create
import clicktrack.multiplatform.generated.resources.click_track_list_empty_metronome
import clicktrack.multiplatform.generated.resources.click_track_list_empty_text
import clicktrack.multiplatform.generated.resources.click_track_list_empty_title
import clicktrack.multiplatform.generated.resources.click_track_list_metronome_hidden
import clicktrack.multiplatform.generated.resources.click_track_list_mixed_meter
import clicktrack.multiplatform.generated.resources.click_track_list_more_options
import clicktrack.multiplatform.generated.resources.click_track_list_now_playing_cue
import clicktrack.multiplatform.generated.resources.click_track_list_now_playing_pause
import clicktrack.multiplatform.generated.resources.click_track_list_now_playing_resume
import clicktrack.multiplatform.generated.resources.click_track_list_now_playing_stop
import clicktrack.multiplatform.generated.resources.click_track_list_pause_track
import clicktrack.multiplatform.generated.resources.click_track_list_play_track
import clicktrack.multiplatform.generated.resources.click_track_list_reorder_hint
import clicktrack.multiplatform.generated.resources.click_track_list_screen_title
import clicktrack.multiplatform.generated.resources.click_track_list_section_title
import clicktrack.multiplatform.generated.resources.click_track_list_undo
import clicktrack.multiplatform.generated.resources.general_cancel
import clicktrack.multiplatform.generated.resources.general_metronome_click_track_title
import clicktrack.multiplatform.generated.resources.metronome_bpm_label
import clicktrack.multiplatform.generated.resources.play_click_track_export_to_audio_file
import clicktrack.multiplatform.generated.resources.play_click_track_started_export
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModel
import com.vsevolodganin.clicktrack.list.ClickTrackSummary
import com.vsevolodganin.clicktrack.list.MetronomeShortcutMode
import com.vsevolodganin.clicktrack.list.MetronomeShortcutState
import com.vsevolodganin.clicktrack.list.isVisible
import com.vsevolodganin.clicktrack.list.summary
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBar
import com.vsevolodganin.clicktrack.ui.piece.MetronomeShortcut
import com.vsevolodganin.clicktrack.ui.piece.PlayPauseIcon
import com.vsevolodganin.clicktrack.ui.piece.TempoStaircase
import com.vsevolodganin.clicktrack.ui.piece.rememberLivePlayPosition
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_2
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import com.vsevolodganin.clicktrack.utils.compose.withFabPadding
import com.vsevolodganin.clicktrack.utils.time.rem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ClickTrackListScreenView(viewModel: ClickTrackListViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf { lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset < FAB_COLLAPSE_SCROLL_PX }
    }

    val actions = remember(viewModel, snackbarHostState, coroutineScope) {
        ListActions(
            viewModel = viewModel,
            showSnackbar = { message, actionLabel, onAction ->
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = message(),
                        actionLabel = actionLabel?.invoke(),
                        duration = SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) onAction()
                }
            },
        )
    }

    Scaffold(
        topBar = { TopBar(viewModel) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = FabPosition.End,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(Res.string.click_track_list_add)) },
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                expanded = isFabExpanded,
                onClick = viewModel::onAddClick,
                shape = RoundedCornerShape(28.dp),
            )
        },
        bottomBar = { NowPlayingBar(state, viewModel) },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            state = state,
            viewModel = viewModel,
            actions = actions,
            lazyListState = lazyListState,
            paddingValues = paddingValues,
        )
    }
}

@Composable
private fun Content(
    state: ClickTrackListState,
    viewModel: ClickTrackListViewModel,
    actions: ListActions,
    lazyListState: LazyListState,
    paddingValues: PaddingValues,
) {
    val items by rememberUpdatedState(state.items)
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromIndex = items.indexOfFirst { it.listKey() == from.key }
        val toIndex = items.indexOfFirst { it.listKey() == to.key }
        if (fromIndex >= 0 && toIndex >= 0) viewModel.onItemMove(fromIndex, toIndex)
    }
    val colors = ListColors.current()

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = paddingValues.withFabPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = TOP_SPACER_KEY) {
            Spacer(Modifier.height(4.dp))
        }

        val metronome = state.metronome
        if (metronome != null && metronome.isVisible) {
            item(key = METRONOME_KEY) {
                MetronomeShortcut(
                    state = metronome,
                    onClick = viewModel::onMetronomeClick,
                    onTogglePlay = viewModel::onMetronomeTogglePlay,
                    onBpmChange = viewModel::onMetronomeBpmChange,
                    onExpandedChange = viewModel::onMetronomeExpandedChange,
                    onHide = actions::hideMetronome,
                    modifier = Modifier
                        .animateItem()
                        .widthIn(max = CONTENT_MAX_WIDTH)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (state.items.isEmpty()) {
            item(key = EMPTY_KEY) {
                EmptyState(
                    onCreateClick = viewModel::onAddClick,
                    onMetronomeClick = if (metronome?.isVisible == false) viewModel::onMetronomeShow else viewModel::onMetronomeClick,
                    modifier = Modifier
                        .animateItem()
                        .widthIn(max = CONTENT_MAX_WIDTH),
                )
            }
        } else {
            item(key = HEADER_KEY) {
                SectionHeader(
                    count = state.items.size,
                    modifier = Modifier
                        .animateItem()
                        .widthIn(max = CONTENT_MAX_WIDTH),
                )
            }
        }

        items(items = state.items, key = { it.listKey() }) { clickTrack ->
            ReorderableItem(state = reorderableLazyListState, key = clickTrack.listKey()) { isDragging ->
                val playback = state.playback?.takeIf { it.id == clickTrack.id }
                SwipeToDelete(
                    onDeleted = { actions.removeItem(clickTrack) },
                    contentPadding = 6.dp,
                    modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH),
                ) {
                    ClickTrackCard(
                        clickTrack = clickTrack,
                        playProgress = playback?.progress,
                        isDragging = isDragging,
                        colors = colors,
                        actions = actions,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .longPressDraggableHandle(onDragStopped = { viewModel.onItemMoveFinished() }),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(viewModel: ClickTrackListViewModel) {
    DarkTopAppBar(
        title = {
            Text(text = stringResource(Res.string.click_track_list_screen_title))
        },
        navigationIcon = {
            IconButton(onClick = viewModel::onMenuClick) {
                Icon(imageVector = Icons.Default.Menu, contentDescription = null)
            }
        },
    )
}

@Composable
private fun SectionHeader(count: Int, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
    ) {
        Text(
            text = stringResource(Res.string.click_track_list_section_title, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(Res.string.click_track_list_reorder_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ClickTrackCard(
    clickTrack: ClickTrackWithDatabaseId,
    playProgress: PlayProgress?,
    isDragging: Boolean,
    colors: ListColors,
    actions: ListActions,
    modifier: Modifier = Modifier,
) {
    val summary = remember(clickTrack.value) { clickTrack.value.summary() }
    val isActive = playProgress != null
    val isPlaying = playProgress?.isPaused == false
    val position = rememberLivePlayPosition(playProgress)

    Card(
        onClick = { actions.viewModel.onItemClick(clickTrack.id) },
        shape = RoundedCornerShape(16.dp),
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 8.dp else 0.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = clickTrack.value.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = summary.metaLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val playDescription = stringResource(
                    if (isPlaying) Res.string.click_track_list_pause_track else Res.string.click_track_list_play_track,
                    clickTrack.value.name,
                )
                FilledIconButton(
                    onClick = { actions.viewModel.onItemTogglePlay(clickTrack.id) },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primary else colors.idlePlayButton,
                        contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .semantics { contentDescription = playDescription },
                ) {
                    PlayPauseIcon(isPlaying = isPlaying)
                }

                ItemMenu(clickTrack, actions)
            }

            TempoStaircase(
                summary = summary,
                baseColor = colors.staircase,
                playedColor = colors.staircasePlayed,
                playedFraction = { position.value?.let(summary::progressFractionAt) },
                modifier = Modifier
                    .padding(end = 12.dp)
                    .fillMaxWidth()
                    .height(32.dp),
            )
        }
    }
}

@Composable
private fun ItemMenu(clickTrack: ClickTrackWithDatabaseId, actions: ListActions) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(Res.string.click_track_list_more_options, clickTrack.value.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuItem(Res.string.click_track_list_edit, Icons.Default.Edit) {
                expanded = false
                actions.viewModel.onItemEdit(clickTrack.id)
            }
            MenuItem(Res.string.click_track_list_duplicate, Icons.Default.ContentCopy) {
                expanded = false
                actions.viewModel.onItemDuplicate(clickTrack.id)
            }
            MenuItem(Res.string.play_click_track_export_to_audio_file, Icons.Outlined.AudioFile) {
                expanded = false
                actions.exportItem(clickTrack)
            }
            MenuItem(Res.string.click_track_list_delete, Icons.Default.Delete) {
                expanded = false
                actions.removeItem(clickTrack)
            }
        }
    }
}

@Composable
private fun MenuItem(
    text: StringResource,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(stringResource(text)) },
        leadingIcon = { Icon(imageVector = icon, contentDescription = null) },
        onClick = onClick,
    )
}

@Composable
private fun EmptyState(onCreateClick: () -> Unit, onMetronomeClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ListColors.current()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .width(180.dp)
                .height(64.dp),
        ) {
            for ((weight, height, highlighted) in EMPTY_STATE_BARS) {
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(64.dp * height)
                        .background(if (highlighted) MaterialTheme.colorScheme.primary else colors.staircase, RoundedCornerShape(4.dp)),
                )
            }
        }
        Text(
            text = stringResource(Res.string.click_track_list_empty_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text = stringResource(Res.string.click_track_list_empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onCreateClick) {
            Text(stringResource(Res.string.click_track_list_empty_create))
        }
        TextButton(onClick = onMetronomeClick) {
            Text(stringResource(Res.string.click_track_list_empty_metronome), color = colors.staircasePlayed)
        }
    }
}

@Composable
private fun NowPlayingBar(state: ClickTrackListState, viewModel: ClickTrackListViewModel) {
    val nowPlaying = state.nowPlaying()
    var lastNowPlaying by remember { mutableStateOf(nowPlaying) }
    if (nowPlaying != null) lastNowPlaying = nowPlaying

    AnimatedVisibility(
        visible = nowPlaying != null,
        enter = expandVertically(expandFrom = Alignment.Top),
        exit = shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        val shown = lastNowPlaying ?: return@AnimatedVisibility
        val position = rememberLivePlayPosition(shown.progress)

        Surface(
            onClick = viewModel::onNowPlayingClick,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
        ) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                val summary = shown.summary
                if (summary != null) {
                    LinearProgressIndicator(
                        progress = { position.value?.let(summary::progressFractionAt) ?: 0f },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .height(68.dp)
                        .padding(start = 16.dp, end = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = shown.title ?: stringResource(Res.string.general_metronome_click_track_title),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        NowPlayingSubtitle(shown, position)
                    }

                    val isPaused = shown.progress.isPaused
                    val toggleDescription = stringResource(
                        if (isPaused) Res.string.click_track_list_now_playing_resume else Res.string.click_track_list_now_playing_pause,
                    )
                    FilledIconButton(
                        onClick = viewModel::onNowPlayingTogglePause,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = toggleDescription },
                    ) {
                        PlayPauseIcon(isPlaying = !isPaused)
                    }
                    IconButton(onClick = viewModel::onNowPlayingStop) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(Res.string.click_track_list_now_playing_stop),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingSubtitle(nowPlaying: NowPlaying, position: State<Duration?>) {
    val summary = nowPlaying.summary
    val bpmLabel = stringResource(Res.string.metronome_bpm_label)
    val text = if (summary == null) {
        val metronome = nowPlaying.metronome
        if (metronome == null) "" else "${metronome.bpm.value} $bpmLabel · ${metronome.timeSignature.label()}"
    } else {
        val cueIndex by remember(summary, position) { derivedStateOf { position.value?.let(summary::segmentIndexAt) ?: 0 } }
        val elapsedSeconds by remember(summary, position) {
            derivedStateOf {
                val value = position.value ?: Duration.ZERO
                if (summary.duration > Duration.ZERO) (value % summary.duration).inWholeSeconds else 0L
            }
        }
        val segment = summary.segments.getOrNull(cueIndex)
        listOfNotNull(
            stringResource(Res.string.click_track_list_now_playing_cue, cueIndex + 1, summary.cueCount),
            segment?.let { "${it.bpm.value} $bpmLabel" },
            segment?.timeSignature?.label(),
            "${elapsedSeconds.seconds.clock()} / ${summary.duration.clock()}",
        ).joinToString(" · ")
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private class NowPlaying(
    val title: String?,
    val summary: ClickTrackSummary?,
    val metronome: MetronomeShortcutState?,
    val progress: PlayProgress,
)

@Composable
private fun ClickTrackListState.nowPlaying(): NowPlaying? {
    val playback = playback ?: return null
    return when (val id = playback.id) {
        is ClickTrackId.Database -> {
            val clickTrack = items.firstOrNull { it.id == id } ?: return null
            val summary = remember(clickTrack.value) { clickTrack.value.summary() }
            NowPlaying(clickTrack.value.name, summary, null, playback.progress)
        }
        ClickTrackId.Builtin.Metronome -> NowPlaying(null, null, metronome, playback.progress)
        else -> null
    }
}

@Composable
private fun ClickTrackSummary.metaLine(): String {
    val bpm = when {
        minBpm == null || maxBpm == null -> null
        minBpm == maxBpm -> stringResource(Res.string.click_track_list_bpm, minBpm.value)
        else -> stringResource(Res.string.click_track_list_bpm_range, minBpm.value, maxBpm.value)
    }
    val meter = when {
        timeSignature != null -> timeSignature.label()
        hasMixedTimeSignatures -> stringResource(Res.string.click_track_list_mixed_meter)
        else -> null
    }
    return listOfNotNull(
        duration.clock(),
        bpm,
        pluralStringResource(Res.plurals.click_track_list_cue_count, cueCount, cueCount),
        meter,
    ).joinToString(" · ")
}

private fun Duration.clock(): String = toComponents { hours, minutes, seconds, _ ->
    val paddedSeconds = seconds.toString().padStart(2, '0')
    if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$paddedSeconds" else "$minutes:$paddedSeconds"
}

private fun TimeSignature.label(): String = "$noteCount/$noteValue"

private fun ClickTrackWithDatabaseId.listKey(): String = "track-${id.value}"

private class ListActions(
    val viewModel: ClickTrackListViewModel,
    private val showSnackbar: (message: suspend () -> String, actionLabel: (suspend () -> String)?, onAction: () -> Unit) -> Unit,
) {
    fun removeItem(clickTrack: ClickTrackWithDatabaseId) {
        viewModel.onItemRemove(clickTrack.id)
        showSnackbar(
            { getString(Res.string.click_track_list_deleted, clickTrack.value.name) },
            { getString(Res.string.click_track_list_undo) },
            viewModel::onItemRemoveUndo,
        )
    }

    fun exportItem(clickTrack: ClickTrackWithDatabaseId) {
        viewModel.onItemExport(clickTrack.id)
        showSnackbar(
            { getString(Res.string.play_click_track_started_export, clickTrack.value.name) },
            { getString(Res.string.general_cancel) },
            { viewModel.onItemExportCancel(clickTrack.id) },
        )
    }

    fun hideMetronome() {
        viewModel.onMetronomeHide()
        showSnackbar(
            { getString(Res.string.click_track_list_metronome_hidden) },
            { getString(Res.string.click_track_list_undo) },
            viewModel::onMetronomeHideUndo,
        )
    }
}

private class ListColors(
    val staircase: Color,
    val staircasePlayed: Color,
    val idlePlayButton: Color,
) {
    companion object {
        @Composable
        fun current(): ListColors {
            val scheme = MaterialTheme.colorScheme
            val isDark = scheme.background.luminance() < 0.5f
            return ListColors(
                staircase = scheme.onSurface.copy(alpha = if (isDark) 0.2f else 0.14f),
                staircasePlayed = if (isDark) lerp(scheme.primary, Color.White, 0.35f) else scheme.primary,
                idlePlayButton = scheme.onSurface.copy(alpha = 0.08f),
            )
        }
    }
}

private val EMPTY_STATE_BARS = listOf(
    Triple(2f, 0.3f, false),
    Triple(2f, 0.5f, false),
    Triple(3f, 0.72f, false),
    Triple(2f, 1f, true),
    Triple(1f, 0.45f, false),
)

private const val FAB_COLLAPSE_SCROLL_PX = 24
private val CONTENT_MAX_WIDTH = 640.dp
private const val TOP_SPACER_KEY = "top-spacer"
private const val METRONOME_KEY = "metronome"
private const val HEADER_KEY = "header"
private const val EMPTY_KEY = "empty"

private class PreviewClickTrackListViewModel(state: ClickTrackListState) : ClickTrackListViewModel {
    override val state: StateFlow<ClickTrackListState> = MutableStateFlow(state)

    override fun onAddClick() = Unit

    override fun onItemClick(id: ClickTrackId.Database) = Unit

    override fun onItemTogglePlay(id: ClickTrackId.Database) = Unit

    override fun onItemEdit(id: ClickTrackId.Database) = Unit

    override fun onItemDuplicate(id: ClickTrackId.Database) = Unit

    override fun onItemExport(id: ClickTrackId.Database) = Unit

    override fun onItemExportCancel(id: ClickTrackId.Database) = Unit

    override fun onItemRemove(id: ClickTrackId.Database) = Unit

    override fun onItemRemoveUndo() = Unit

    override fun onMenuClick() = Unit

    override fun onItemMove(from: Int, to: Int) = Unit

    override fun onItemMoveFinished() = Unit

    override fun onMetronomeClick() = Unit

    override fun onMetronomeTogglePlay() = Unit

    override fun onMetronomeBpmChange(bpmDiff: BeatsPerMinuteOffset) = Unit

    override fun onMetronomeExpandedChange(isExpanded: Boolean) = Unit

    override fun onMetronomeHide() = Unit

    override fun onMetronomeHideUndo() = Unit

    override fun onMetronomeShow() = Unit

    override fun onNowPlayingClick() = Unit

    override fun onNowPlayingTogglePause() = Unit

    override fun onNowPlayingStop() = Unit
}

private fun previewMetronome(mode: MetronomeShortcutMode) = MetronomeShortcutState(
    mode = mode,
    bpm = 120.bpm,
    timeSignature = TimeSignature(4, 4),
    accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.WEAK, BeatAccent.WEAK),
    progress = null,
)

@Preview
@Composable
fun ClickTrackListScreenPreview() = ClickTrackTheme {
    ClickTrackListScreenView(
        viewModel = PreviewClickTrackListViewModel(
            ClickTrackListState(
                items = listOf(
                    PREVIEW_CLICK_TRACK_1,
                    PREVIEW_CLICK_TRACK_2,
                ),
                metronome = previewMetronome(MetronomeShortcutMode.EXPANDED),
                playback = PlaybackState(
                    id = PREVIEW_CLICK_TRACK_1.id,
                    progress = PlayProgress(position = 4.seconds, isPaused = true),
                ),
            ),
        ),
    )
}

@Preview
@Composable
fun EmptyClickTrackListScreenPreview() = ClickTrackTheme {
    ClickTrackListScreenView(
        viewModel = PreviewClickTrackListViewModel(
            ClickTrackListState(
                items = emptyList(),
                metronome = previewMetronome(MetronomeShortcutMode.COLLAPSED),
            ),
        ),
    )
}
