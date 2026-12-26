package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_list_add
import clicktrack.multiplatform.generated.resources.click_track_list_add_empty
import clicktrack.multiplatform.generated.resources.click_track_list_add_empty_description
import clicktrack.multiplatform.generated.resources.click_track_list_add_file
import clicktrack.multiplatform.generated.resources.click_track_list_add_file_description
import clicktrack.multiplatform.generated.resources.click_track_list_add_training
import clicktrack.multiplatform.generated.resources.click_track_list_add_training_description
import clicktrack.multiplatform.generated.resources.click_track_list_empty_description
import clicktrack.multiplatform.generated.resources.click_track_list_empty_generate
import clicktrack.multiplatform.generated.resources.click_track_list_empty_title
import clicktrack.multiplatform.generated.resources.click_track_list_item_description
import clicktrack.multiplatform.generated.resources.click_track_list_screen_title
import clicktrack.multiplatform.generated.resources.click_track_removed
import clicktrack.multiplatform.generated.resources.click_tracks_moved
import clicktrack.multiplatform.generated.resources.click_tracks_removed
import clicktrack.multiplatform.generated.resources.cue_count
import clicktrack.multiplatform.generated.resources.delete_click_tracks_confirmation
import clicktrack.multiplatform.generated.resources.delete_confirmation
import clicktrack.multiplatform.generated.resources.general_menu
import clicktrack.multiplatform.generated.resources.general_pause
import clicktrack.multiplatform.generated.resources.general_play
import clicktrack.multiplatform.generated.resources.general_undo
import clicktrack.multiplatform.generated.resources.selection_share
import com.vsevolodganin.clicktrack.common.collapsed
import com.vsevolodganin.clicktrack.list.ClickTrackListMessage
import com.vsevolodganin.clicktrack.list.ClickTrackListState
import com.vsevolodganin.clicktrack.list.ClickTrackListViewModel
import com.vsevolodganin.clicktrack.list.DockState
import com.vsevolodganin.clicktrack.list.progressOf
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.piece.CueStrip
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBar
import com.vsevolodganin.clicktrack.ui.piece.Dock
import com.vsevolodganin.clicktrack.ui.piece.DragHandle
import com.vsevolodganin.clicktrack.ui.piece.KeepDraggedItemInPlace
import com.vsevolodganin.clicktrack.ui.piece.OptionRow
import com.vsevolodganin.clicktrack.ui.piece.PlayPauseIcon
import com.vsevolodganin.clicktrack.ui.piece.SelectableCard
import com.vsevolodganin.clicktrack.ui.piece.SelectionMark
import com.vsevolodganin.clicktrack.ui.piece.SelectionTopBar
import com.vsevolodganin.clicktrack.ui.piece.keepBelowAppMessages
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_2
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import com.vsevolodganin.clicktrack.utils.time.toClockString
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ClickTrackListScreenView(viewModel: ClickTrackListViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val dock by viewModel.dock.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var isAddSheetOpened by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            if (selectedIds.isEmpty()) {
                TopBar(onMenuClick = viewModel::onMenuClick, onAddClick = { isAddSheetOpened = true })
            } else {
                SelectionTopBar(
                    count = selectedIds.size,
                    isEverythingSelected = selectedIds.size == state.items.size,
                    onClose = viewModel::onSelectionClose,
                    onToggleAll = viewModel::onSelectionToggleAll,
                    deleteConfirmation = state.items.singleOrNull { selectedIds == setOf(it.id) }
                        ?.let { stringResource(Res.string.delete_confirmation, it.value.name) }
                        ?: pluralStringResource(Res.plurals.delete_click_tracks_confirmation, selectedIds.size, selectedIds.size),
                    onDelete = viewModel::onSelectionRemove,
                    extraAction = {
                        IconButton(onClick = viewModel::onSelectionShare) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = stringResource(Res.string.selection_share))
                        }
                    },
                )
            }
        },
        bottomBar = {
            dock?.let {
                Dock(
                    state = it,
                    onClick = viewModel::onDockClick,
                    onTogglePlay = viewModel::onDockTogglePlay,
                    onStop = viewModel::onDockStop,
                    modifier = Modifier.keepBelowAppMessages(),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { paddingValues ->
        when {
            state.items.isNotEmpty() -> Content(
                viewModel = viewModel,
                allItems = state.items,
                selectedIds = selectedIds,
                dock = dock,
                paddingValues = paddingValues,
            )
            !state.isLoading -> EmptyContent(viewModel = viewModel, modifier = Modifier.padding(paddingValues))
        }
    }

    Message(viewModel, snackbarHostState)

    if (isAddSheetOpened) {
        AddSheet(viewModel = viewModel, onDismiss = { isAddSheetOpened = false })
    }
}

@Composable
private fun Message(viewModel: ClickTrackListViewModel, snackbarHostState: SnackbarHostState) {
    val message = viewModel.message.collectAsState().value ?: return
    val text = when (message) {
        is ClickTrackListMessage.Moved -> pluralStringResource(Res.plurals.click_tracks_moved, message.count, message.count)
        is ClickTrackListMessage.Removed -> message.names.singleOrNull()?.let { stringResource(Res.string.click_track_removed, it) }
            ?: pluralStringResource(Res.plurals.click_tracks_removed, message.names.size, message.names.size)
    }
    val undo = stringResource(Res.string.general_undo)

    LaunchedEffect(message, text, undo) {
        val result = snackbarHostState.showSnackbar(message = text, actionLabel = undo, duration = SnackbarDuration.Long)
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.onMessageUndo()
            SnackbarResult.Dismissed -> viewModel.onMessageDismiss()
        }
    }
}

@Composable
private fun Content(
    viewModel: ClickTrackListViewModel,
    allItems: List<ClickTrackWithDatabaseId>,
    selectedIds: Set<ClickTrackId.Database>,
    dock: DockState?,
    paddingValues: PaddingValues,
) {
    val numberOfNonDraggableItems = 1
    val stackLeadId by viewModel.stackLeadId.collectAsState()
    val items = allItems.collapsed(stackLeadId, selectedIds) { it.id }
    var stackLeadOffset by remember { mutableStateOf(0) }
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        viewModel.onItemMove(from.index - numberOfNonDraggableItems, to.index - numberOfNonDraggableItems)
    }

    KeepDraggedItemInPlace(
        listState = lazyListState,
        stackLead = stackLeadId,
        leadIndex = items.indexOfFirst { it.id == stackLeadId } + numberOfNonDraggableItems,
        leadOffset = stackLeadOffset,
    )

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = paddingValues,
    ) {
        item {
            // FIXME: Dummy item to workaround https://github.com/Calvin-LL/Reorderable/issues/4
            Spacer(Modifier.height(6.dp))
        }

        items(items = items, key = { Json.encodeToString(it.id) }) { clickTrack ->
            val key = Json.encodeToString(clickTrack.id)
            ReorderableItem(state = reorderableLazyListState, key = key) { isDragging ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    ClickTrackListItem(
                        clickTrack = clickTrack.value,
                        progress = dock.progressOf(clickTrack.id),
                        isDragging = isDragging,
                        isSelecting = selectedIds.isNotEmpty(),
                        isSelected = clickTrack.id in selectedIds,
                        onToggleSelection = { viewModel.onItemSelectionToggle(clickTrack.id) },
                        onClick = { viewModel.onItemClick(clickTrack.id) },
                        onTogglePlay = { viewModel.onItemTogglePlay(clickTrack.id) },
                        onRemove = { viewModel.onItemRemove(clickTrack.id) },
                        stackSize = if (clickTrack.id == stackLeadId) selectedIds.size else 1,
                        dragHandleModifier = Modifier.draggableHandle(
                            onDragStarted = {
                                stackLeadOffset = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.offset ?: 0
                                viewModel.onItemMoveStarted(clickTrack.id)
                            },
                            onDragStopped = { viewModel.onItemMoveFinished() },
                        ),
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(onMenuClick: () -> Unit, onAddClick: () -> Unit) {
    DarkTopAppBar(
        title = {
            Text(text = stringResource(Res.string.click_track_list_screen_title))
        },
        navigationIcon = {
            IconButton(onClick = onMenuClick) {
                Icon(imageVector = Icons.Default.Menu, contentDescription = stringResource(Res.string.general_menu))
            }
        },
        actions = {
            IconButton(onClick = onAddClick) {
                Icon(imageVector = Icons.Default.Add, contentDescription = stringResource(Res.string.click_track_list_add))
            }
        },
    )
}

@Composable
private fun ClickTrackListItem(
    clickTrack: ClickTrack,
    progress: PlayProgress?,
    isDragging: Boolean,
    isSelecting: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onRemove: () -> Unit,
    stackSize: Int,
    dragHandleModifier: Modifier,
) {
    val contentPadding = 6.dp

    SwipeToDelete(
        onDeleted = onRemove,
        contentPadding = contentPadding,
        isEnabled = !isSelecting,
        modifier = Modifier
            .widthIn(max = MAX_CONTENT_WIDTH)
            .padding(horizontal = 6.dp),
    ) {
        SelectableCard(
            isSelecting = isSelecting,
            isSelected = isSelected,
            onClick = onClick,
            onToggleSelection = onToggleSelection,
            modifier = Modifier
                .padding(contentPadding)
                .fillMaxWidth(),
            shadowElevation = if (isDragging) 6.dp else 0.dp,
            stackSize = stackSize,
        ) {
            Row(
                modifier = Modifier.padding(start = 3.dp, top = 14.dp, end = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DragHandle(modifier = dragHandleModifier, isVisible = !isSelecting || isSelected)

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clickTrack.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = clickTrack.description(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isSelecting) {
                    SelectionMark(
                        isSelected = isSelected,
                        stackSize = stackSize,
                        modifier = Modifier
                            .padding(start = 9.dp)
                            .size(48.dp),
                    )
                } else {
                    ItemPlayButton(
                        isPlaying = progress?.isPaused == false,
                        onClick = onTogglePlay,
                        modifier = Modifier.padding(start = 9.dp),
                    )
                }
            }

            CueStrip(
                clickTrack = clickTrack,
                progress = progress,
                modifier = Modifier
                    .padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 14.dp)
                    .fillMaxWidth()
                    .height(44.dp),
            )
        }
    }
}

@Composable
private fun ItemPlayButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(if (isPlaying) Res.string.general_pause else Res.string.general_play)

    FilledIconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = description },
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isPlaying) colors.primary else colors.controlContainer,
            contentColor = if (isPlaying) colors.onPrimary else colors.onSurface,
        ),
    ) {
        PlayPauseIcon(isPlaying)
    }
}

@Composable
private fun ClickTrack.description(): String {
    val tempos = cues.map { (it.bpm + tempoOffset).value }
    val slowest = tempos.minOrNull() ?: 0
    val fastest = tempos.maxOrNull() ?: 0
    return stringResource(
        Res.string.click_track_list_item_description,
        durationInTime.toClockString(),
        if (slowest == fastest) "$slowest" else "$slowest–$fastest",
        pluralStringResource(Res.plurals.cue_count, cues.size, cues.size),
    )
}

@Composable
private fun EmptyContent(viewModel: ClickTrackListViewModel, modifier: Modifier = Modifier) {
    val isLandscape = isSystemInLandscape()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = if (isLandscape) MAX_CONTENT_WIDTH else 480.dp)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!isLandscape) {
                EmptyIllustration(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .fillMaxWidth()
                        .height(112.dp),
                )
            }
            Text(text = stringResource(Res.string.click_track_list_empty_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(Res.string.click_track_list_empty_description),
                modifier = Modifier.padding(bottom = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isLandscape) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyActions(viewModel = viewModel, buttonModifier = Modifier.weight(1f))
                }
            } else {
                EmptyActions(viewModel = viewModel, buttonModifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun EmptyActions(viewModel: ClickTrackListViewModel, buttonModifier: Modifier) {
    Button(onClick = viewModel::onAddClick, modifier = buttonModifier.height(56.dp)) {
        Text(text = stringResource(Res.string.click_track_list_add), style = MaterialTheme.typography.titleMedium)
    }
    Button(
        onClick = viewModel::onTrainingClick,
        modifier = buttonModifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.controlContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Text(text = stringResource(Res.string.click_track_list_empty_generate), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun EmptyIllustration(modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((weight, level) in EMPTY_ILLUSTRATION) {
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.controlContainer),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(level)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSheet(viewModel: ClickTrackListViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        AddOptions(
            onEmpty = {
                onDismiss()
                viewModel.onAddClick()
            },
            onTraining = {
                onDismiss()
                viewModel.onTrainingClick()
            },
            onFile = {
                onDismiss()
                viewModel.onAddFromFileClick()
            },
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                .navigationBarsPadding(),
        )
    }
}

@Composable
private fun AddOptions(onEmpty: () -> Unit, onTraining: () -> Unit, onFile: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.click_track_list_add),
            modifier = Modifier.padding(bottom = 10.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        OptionRow(
            icon = Icons.Default.Edit,
            title = stringResource(Res.string.click_track_list_add_empty),
            description = stringResource(Res.string.click_track_list_add_empty_description),
            onClick = onEmpty,
        )
        OptionRow(
            icon = Icons.Default.SignalCellularAlt,
            title = stringResource(Res.string.click_track_list_add_training),
            description = stringResource(Res.string.click_track_list_add_training_description),
            onClick = onTraining,
        )
        OptionRow(
            icon = Icons.Default.FileOpen,
            title = stringResource(Res.string.click_track_list_add_file),
            description = stringResource(Res.string.click_track_list_add_file_description),
            onClick = onFile,
        )
    }
}

private val MAX_CONTENT_WIDTH = 640.dp
private val EMPTY_ILLUSTRATION = listOf(2f to 0.4f, 2f to 0.7f, 1f to 0.5f, 3f to 1f, 2f to 0.6f)

@Preview
@Composable
fun ClickTrackListScreenPreview(isEmpty: Boolean = false, isPlaying: Boolean = true, isSelecting: Boolean = false) = ClickTrackTheme {
    val progress = PlayProgress(position = 3.seconds, isPaused = true)

    ClickTrackListScreenView(
        viewModel = object : ClickTrackListViewModel {
            override val state: StateFlow<ClickTrackListState> = MutableStateFlow(
                ClickTrackListState(
                    items = if (isEmpty) emptyList() else listOf(PREVIEW_CLICK_TRACK_1, PREVIEW_CLICK_TRACK_2),
                ),
            )

            override val dock: StateFlow<DockState?> = MutableStateFlow(
                if (isPlaying && !isEmpty) {
                    DockState.ClickTrack(PREVIEW_CLICK_TRACK_1, progress)
                } else {
                    DockState.Metronome(
                        bpm = 90.bpm,
                        timeSignature = TimeSignature(4, 4),
                        accents = listOf(BeatAccent.STRONG, BeatAccent.WEAK, BeatAccent.WEAK, BeatAccent.WEAK),
                        progress = null,
                    )
                },
            )

            override val message: StateFlow<ClickTrackListMessage?> = MutableStateFlow(null)

            override val stackLeadId: StateFlow<ClickTrackId.Database?> = MutableStateFlow(null)

            override val selectedIds: StateFlow<Set<ClickTrackId.Database>> = MutableStateFlow(
                if (isSelecting) setOf(PREVIEW_CLICK_TRACK_2.id) else emptySet(),
            )

            override fun onAddClick() = Unit

            override fun onTrainingClick() = Unit

            override fun onAddFromFileClick() = Unit

            override fun onItemClick(id: ClickTrackId.Database) = Unit

            override fun onItemTogglePlay(id: ClickTrackId.Database) = Unit

            override fun onItemRemove(id: ClickTrackId.Database) = Unit

            override fun onItemSelectionToggle(id: ClickTrackId.Database) = Unit

            override fun onSelectionToggleAll() = Unit

            override fun onSelectionClose() = Unit

            override fun onSelectionShare() = Unit

            override fun onSelectionRemove() = Unit

            override fun onMessageUndo() = Unit

            override fun onMessageDismiss() = Unit

            override fun onDockClick() = Unit

            override fun onDockTogglePlay() = Unit

            override fun onDockStop() = Unit

            override fun onMenuClick() = Unit

            override fun onItemMoveStarted(id: ClickTrackId.Database) = Unit

            override fun onItemMove(from: Int, to: Int) = Unit

            override fun onItemMoveFinished() = Unit
        },
    )
}

@Preview
@Composable
fun EmptyClickTrackListScreenPreview() = ClickTrackListScreenPreview(isEmpty = true)

@Preview
@Composable
fun SelectingClickTrackListScreenPreview() = ClickTrackListScreenPreview(isSelecting = true)

@Preview
@Composable
fun AddOptionsPreview() = ClickTrackTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        AddOptions(onEmpty = {}, onTraining = {}, onFile = {}, modifier = Modifier.padding(20.dp))
    }
}
