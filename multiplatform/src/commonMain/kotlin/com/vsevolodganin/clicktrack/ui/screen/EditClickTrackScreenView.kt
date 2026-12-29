package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_removed
import clicktrack.multiplatform.generated.resources.cues_removed
import clicktrack.multiplatform.generated.resources.delete_confirmation
import clicktrack.multiplatform.generated.resources.delete_cues_confirmation
import clicktrack.multiplatform.generated.resources.edit_click_track_add_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_all_tempos
import clicktrack.multiplatform.generated.resources.edit_click_track_decrease_all_tempos
import clicktrack.multiplatform.generated.resources.edit_click_track_delete_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_duplicate_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_increase_all_tempos
import clicktrack.multiplatform.generated.resources.edit_click_track_last_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_leave_description
import clicktrack.multiplatform.generated.resources.edit_click_track_leave_discard
import clicktrack.multiplatform.generated.resources.edit_click_track_leave_title
import clicktrack.multiplatform.generated.resources.edit_click_track_repeated_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_repeated_cues
import clicktrack.multiplatform.generated.resources.edit_click_track_screen_title
import clicktrack.multiplatform.generated.resources.edit_click_track_title_hint
import clicktrack.multiplatform.generated.resources.edit_click_track_undo
import clicktrack.multiplatform.generated.resources.general_save
import clicktrack.multiplatform.generated.resources.general_undo
import clicktrack.multiplatform.generated.resources.play_click_track_cue_position
import clicktrack.multiplatform.generated.resources.play_click_track_next_cue
import clicktrack.multiplatform.generated.resources.play_click_track_previous_cue
import clicktrack.multiplatform.generated.resources.play_click_track_repeat
import clicktrack.multiplatform.generated.resources.play_click_track_repeat_off
import clicktrack.multiplatform.generated.resources.play_click_track_repeat_track
import com.vsevolodganin.clicktrack.common.collapsed
import com.vsevolodganin.clicktrack.edit.EditClickTrackState
import com.vsevolodganin.clicktrack.edit.EditClickTrackViewModel
import com.vsevolodganin.clicktrack.edit.EditCueState
import com.vsevolodganin.clicktrack.edit.RemovedCues
import com.vsevolodganin.clicktrack.edit.toClickTrack
import com.vsevolodganin.clicktrack.edit.toEditState
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TempoCurve
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.isRepeated
import com.vsevolodganin.clicktrack.model.repeatedSection
import com.vsevolodganin.clicktrack.model.tempoRange
import com.vsevolodganin.clicktrack.model.tempoText
import com.vsevolodganin.clicktrack.ui.piece.CueEditor
import com.vsevolodganin.clicktrack.ui.piece.CueEditorStates
import com.vsevolodganin.clicktrack.ui.piece.CueStrip
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.DeleteConfirmationDialog
import com.vsevolodganin.clicktrack.ui.piece.DragHandle
import com.vsevolodganin.clicktrack.ui.piece.KeepDraggedItemInPlace
import com.vsevolodganin.clicktrack.ui.piece.NameField
import com.vsevolodganin.clicktrack.ui.piece.NumberEditorState
import com.vsevolodganin.clicktrack.ui.piece.NumberInputFormat
import com.vsevolodganin.clicktrack.ui.piece.RepeatSheet
import com.vsevolodganin.clicktrack.ui.piece.SelectableCard
import com.vsevolodganin.clicktrack.ui.piece.SelectionMark
import com.vsevolodganin.clicktrack.ui.piece.SelectionTopBar
import com.vsevolodganin.clicktrack.ui.piece.Stepper
import com.vsevolodganin.clicktrack.ui.piece.TempoText
import com.vsevolodganin.clicktrack.ui.piece.cueDisplayName
import com.vsevolodganin.clicktrack.ui.piece.description
import com.vsevolodganin.clicktrack.ui.piece.finishNumberEditingOnOutsideTouch
import com.vsevolodganin.clicktrack.ui.piece.tempoFillLevel
import com.vsevolodganin.clicktrack.ui.piece.tempoFillPath
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_GRADUAL_TEMPO_CLICK_TRACK
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import com.vsevolodganin.clicktrack.utils.compose.isSystemInLandscape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun EditClickTrackScreenView(viewModel: EditClickTrackViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val editorStates = remember { EditClickTrackEditorStates() }

    Scaffold(
        topBar = {
            val selectionIds by viewModel.selectionIds.collectAsState()
            if (selectionIds.isEmpty()) {
                TopBar(viewModel)
            } else {
                SelectionBar(
                    viewModel = viewModel,
                    selectionIds = selectionIds,
                    cues = state?.cues.orEmpty(),
                    snackbarHostState = snackbarHostState,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
            .imePadding()
            .finishNumberEditingOnOutsideTouch(editorStates.tempoOffset, *editorStates.cue.all),
    ) { paddingValues ->
        val loadedState = state ?: return@Scaffold
        if (isSystemInLandscape()) {
            LandscapeContent(viewModel, loadedState, editorStates, Modifier.padding(paddingValues))
        } else {
            PortraitContent(viewModel, loadedState, editorStates, paddingValues)
        }
    }

    RemovedMessage(viewModel, snackbarHostState)
    LeaveConfirmation(viewModel)
}

@Composable
private fun LeaveConfirmation(viewModel: EditClickTrackViewModel) {
    val isShown by viewModel.isLeaveConfirmationShown.collectAsState()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isShown) {
        if (isShown) focusManager.clearFocus()
    }

    if (isShown) {
        AlertDialog(
            onDismissRequest = viewModel::onLeaveCancel,
            title = { Text(stringResource(Res.string.edit_click_track_leave_title)) },
            text = { Text(stringResource(Res.string.edit_click_track_leave_description)) },
            confirmButton = {
                TextButton(onClick = viewModel::onLeaveSave) { Text(stringResource(Res.string.general_save)) }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onLeaveDiscard) { Text(stringResource(Res.string.edit_click_track_leave_discard)) }
            },
        )
    }
}

private class EditClickTrackEditorStates {
    val tempoOffset = NumberEditorState()
    val cue = CueEditorStates()
}

@Composable
private fun TopBar(viewModel: EditClickTrackViewModel) {
    DarkTopAppBarWithBack(
        onBackClick = viewModel::onBackClick,
        title = { Text(stringResource(Res.string.edit_click_track_screen_title)) },
        actions = {
            UndoButton(canUndo = viewModel.canUndo, onClick = viewModel::onUndoClick)
            IconButton(onClick = viewModel::onDoneClick) {
                Icon(imageVector = Icons.Default.Check, contentDescription = stringResource(Res.string.general_save))
            }
        },
    )
}

@Composable
private fun SelectionBar(
    viewModel: EditClickTrackViewModel,
    selectionIds: Set<String>,
    cues: List<EditCueState>,
    snackbarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val lastCueMessage = stringResource(Res.string.edit_click_track_last_cue)
    val selectedCount = selectionIds.size
    val isEverythingSelected = selectedCount == cues.size
    val singleIndex = cues.indexOfFirst { it.id in selectionIds }.takeIf { selectedCount == 1 && it >= 0 }
    val showLastCueMessage: () -> Unit = { scope.launch { snackbarHostState.showSnackbar(lastCueMessage) } }

    SelectionTopBar(
        count = selectedCount,
        isEverythingSelected = isEverythingSelected,
        onClose = viewModel::onSelectionClose,
        onToggleAll = viewModel::onSelectionToggleAll,
        deleteConfirmation = singleIndex
            ?.let { stringResource(Res.string.delete_confirmation, cueDisplayName(cues[it].cue.name, it)) }
            ?: pluralStringResource(Res.plurals.delete_cues_confirmation, selectedCount, selectedCount),
        onDelete = viewModel::onSelectionRemove,
        onDeleteUnavailable = showLastCueMessage.takeIf { isEverythingSelected },
        extraAction = { UndoButton(canUndo = viewModel.canUndo, onClick = viewModel::onUndoClick) },
    )
}

@Composable
private fun UndoButton(canUndo: StateFlow<Boolean>, onClick: () -> Unit) {
    val isEnabled by canUndo.collectAsState()

    IconButton(onClick = onClick, enabled = isEnabled) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Undo,
            contentDescription = stringResource(Res.string.edit_click_track_undo),
            modifier = Modifier.alpha(if (isEnabled) 1f else 0.38f),
        )
    }
}

@Composable
private fun RemovedMessage(viewModel: EditClickTrackViewModel, snackbarHostState: SnackbarHostState) {
    val removedCues = viewModel.removedCues.collectAsState().value ?: return
    val message = if (removedCues.count == 1) {
        stringResource(Res.string.click_track_removed, cueDisplayName(removedCues.firstName, removedCues.firstIndex))
    } else {
        pluralStringResource(Res.plurals.cues_removed, removedCues.count, removedCues.count)
    }
    val undo = stringResource(Res.string.general_undo)

    LaunchedEffect(removedCues, message, undo) {
        val result = snackbarHostState.showSnackbar(message = message, actionLabel = undo, duration = SnackbarDuration.Long)
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.onUndoClick()
            SnackbarResult.Dismissed -> viewModel.onRemovedMessageDismiss()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PortraitContent(
    viewModel: EditClickTrackViewModel,
    state: EditClickTrackState,
    editorStates: EditClickTrackEditorStates,
    paddingValues: PaddingValues,
) {
    var isCueOpened by rememberSaveable { mutableStateOf(false) }

    CueList(
        viewModel = viewModel,
        state = state,
        tempoOffsetEditorState = editorStates.tempoOffset,
        activeCueIndex = state.selectedCueIndex.takeIf { isCueOpened },
        onCueOpen = {
            viewModel.onCueSheetOpened()
            isCueOpened = true
        },
        contentPadding = paddingValues,
    )

    if (isCueOpened) {
        ModalBottomSheet(
            onDismissRequest = { isCueOpened = false },
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        ) {
            val scrollState = rememberScrollState()
            CuePanel(
                viewModel = viewModel,
                state = state,
                editorStates = editorStates.cue,
                onRemoved = { isCueOpened = false },
                hasUndo = true,
                scrollState = scrollState,
                modifier = Modifier
                    .finishNumberEditingOnOutsideTouch(*editorStates.cue.all)
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
                    .navigationBarsPadding(),
            )
        }
    }
}

@Composable
private fun LandscapeContent(
    viewModel: EditClickTrackViewModel,
    state: EditClickTrackState,
    editorStates: EditClickTrackEditorStates,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxSize()) {
        CueList(
            viewModel = viewModel,
            state = state,
            tempoOffsetEditorState = editorStates.tempoOffset,
            activeCueIndex = state.selectedCueIndex,
            onCueOpen = {},
            contentPadding = PaddingValues(),
            modifier = Modifier.weight(1f),
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            val scrollState = rememberScrollState()
            CuePanel(
                viewModel = viewModel,
                state = state,
                editorStates = editorStates.cue,
                onRemoved = {},
                hasUndo = false,
                scrollState = scrollState,
                modifier = Modifier
                    .verticalScroll(scrollState)
                    .padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun CueList(
    viewModel: EditClickTrackViewModel,
    state: EditClickTrackState,
    tempoOffsetEditorState: NumberEditorState,
    activeCueIndex: Int?,
    onCueOpen: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val selectionIds by viewModel.selectionIds.collectAsState()
    val isSelecting = selectionIds.isNotEmpty()
    val stackLeadId by viewModel.stackLeadId.collectAsState()
    val cues = state.cues.collapsed(stackLeadId, selectionIds) { it.id }
    var stackLeadOffset by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()
    val reorderableListState = rememberReorderableLazyListState(listState) { from, to ->
        viewModel.onItemMove(from.index - NUMBER_OF_ITEMS_BEFORE_CUES, to.index - NUMBER_OF_ITEMS_BEFORE_CUES)
    }

    LaunchedEffect(state.selectedCueId) {
        val itemIndex = state.selectedCueIndex + NUMBER_OF_ITEMS_BEFORE_CUES
        if (state.selectedCueId != null && listState.layoutInfo.visibleItemsInfo.none { it.index == itemIndex }) {
            listState.animateScrollToItem(itemIndex)
        }
    }

    KeepDraggedItemInPlace(
        listState = listState,
        stackLead = stackLeadId,
        leadIndex = cues.indexOfFirst { it.id == stackLeadId } + NUMBER_OF_ITEMS_BEFORE_CUES,
        leadOffset = stackLeadOffset,
    )

    val clickTrack = remember(state) { state.toClickTrack() }
    val tempoRange = remember(clickTrack) { clickTrack.tempoRange() }
    val section = clickTrack.repeatedSection

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item {
            NameField(
                name = state.name,
                onNameChange = viewModel::onNameChange,
                textStyle = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                placeholder = { Text(text = stringResource(Res.string.edit_click_track_title_hint)) },
            )
        }

        item {
            CueStrip(
                clickTrack = clickTrack,
                selectedCueIndex = activeCueIndex,
                section = section,
                modifier = Modifier
                    .padding(start = 16.dp, top = 14.dp, end = 16.dp)
                    .fillMaxWidth()
                    .height(56.dp),
            )
        }

        item {
            TempoOffset(
                viewModel = viewModel,
                offset = state.tempoOffset.value,
                editorState = tempoOffsetEditorState,
                modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 10.dp),
            )
        }

        item {
            Repeat(
                viewModel = viewModel,
                clickTrack = clickTrack,
                selectedCueIndex = state.selectedCueIndex,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            )
        }

        itemsIndexed(items = cues, key = { _, cue -> cue.id }) { index, cue ->
            val cueIndex = if (cues.size == state.cues.size) index else state.cues.indexOf(cue)
            ReorderableItem(state = reorderableListState, key = cue.id) { isDragging ->
                RemovableItem(
                    isRemovable = state.cues.size > 1,
                    isSwipeEnabled = !isSelecting,
                    onRemove = { viewModel.onCueRemove(cue.id) },
                ) {
                    CueListItem(
                        cue = cue.cue,
                        index = cueIndex,
                        isRepeated = section?.let { cueIndex in it.indices },
                        tempoOffset = state.tempoOffset,
                        tempoRange = tempoRange,
                        isActive = index == activeCueIndex && !isSelecting,
                        isDragging = isDragging,
                        isSelecting = isSelecting,
                        isSelected = cue.id in selectionIds,
                        onToggleSelection = { viewModel.onCueSelectionToggle(cue.id) },
                        onClick = {
                            viewModel.onCueSelect(cue.id)
                            onCueOpen()
                        },
                        stackSize = if (cue.id == stackLeadId) selectionIds.size else 1,
                        dragHandleModifier = Modifier.draggableHandle(
                            onDragStarted = {
                                stackLeadOffset = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == cue.id }?.offset ?: 0
                                viewModel.onItemMoveStarted(cue.id)
                            },
                            onDragStopped = { viewModel.onItemMoveFinished() },
                        ),
                    )
                }
            }
        }

        item {
            WideButton(
                icon = Icons.Default.Add,
                text = stringResource(Res.string.edit_click_track_add_cue),
                onClick = {
                    viewModel.onAddCueClick()
                    onCueOpen()
                },
                height = 56.dp,
                modifier = Modifier
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TempoOffset(
    viewModel: EditClickTrackViewModel,
    offset: Int,
    editorState: NumberEditorState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!editorState.isEditing) {
            Text(
                text = stringResource(Res.string.edit_click_track_all_tempos),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Stepper(
            value = signedNumber(offset),
            onValueSet = { viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(it.coerceIn(TEMPO_OFFSET_RANGE))) },
            onDecrease = { viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(offset - 1)) },
            onIncrease = { viewModel.onTempoOffsetChange(BeatsPerMinuteOffset(offset + 1)) },
            decreaseDescription = stringResource(Res.string.edit_click_track_decrease_all_tempos),
            increaseDescription = stringResource(Res.string.edit_click_track_increase_all_tempos),
            editorState = editorState,
            format = NumberInputFormat.SIGNED,
            canDecrease = offset > TEMPO_OFFSET_RANGE.first,
            canIncrease = offset < TEMPO_OFFSET_RANGE.last,
            minValueWidth = 44.dp,
        )
    }
}

@Composable
private fun Repeat(
    viewModel: EditClickTrackViewModel,
    clickTrack: ClickTrack,
    selectedCueIndex: Int,
    modifier: Modifier = Modifier,
) {
    val section = clickTrack.repeatedSection
    var isSheetOpened by rememberSaveable { mutableStateOf(false) }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(Res.string.play_click_track_repeat),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WideButton(
            icon = Icons.Default.Repeat,
            text = when {
                section != null ->
                    pluralStringResource(
                        Res.plurals.edit_click_track_repeated_cues,
                        section.indices.count().coerceAtMost(2),
                        section.cueNumbers,
                    )
                clickTrack.loop -> stringResource(Res.string.play_click_track_repeat_track)
                else -> stringResource(Res.string.play_click_track_repeat_off)
            },
            onClick = { if (clickTrack.cues.size > 1) isSheetOpened = true else viewModel.onLoopChange(!clickTrack.isRepeated) },
            height = 48.dp,
        )
    }

    RepeatSheet(
        isOpened = isSheetOpened,
        clickTrack = clickTrack,
        section = section,
        currentCueIndex = { selectedCueIndex },
        onLoopChange = viewModel::onLoopChange,
        onSectionChange = viewModel::onSectionChange,
        onDismiss = { isSheetOpened = false },
    )
}

private fun signedNumber(value: Int): String = when {
    value > 0 -> "+$value"
    value < 0 -> "−${-value}"
    else -> "±0"
}

@Composable
private fun RemovableItem(isRemovable: Boolean, isSwipeEnabled: Boolean, onRemove: () -> Unit, content: @Composable () -> Unit) {
    val modifier = Modifier.padding(horizontal = 16.dp - CUE_PADDING)
    if (isRemovable) {
        SwipeToDelete(
            onDeleted = onRemove,
            modifier = modifier,
            contentPadding = CUE_PADDING,
            isEnabled = isSwipeEnabled,
            content = content,
        )
    } else {
        Box(modifier = modifier) { content() }
    }
}

@Composable
private fun CueListItem(
    cue: Cue,
    index: Int,
    isRepeated: Boolean?,
    tempoOffset: BeatsPerMinuteOffset,
    tempoRange: IntRange,
    isActive: Boolean,
    isDragging: Boolean,
    isSelecting: Boolean,
    isSelected: Boolean,
    onToggleSelection: () -> Unit,
    onClick: () -> Unit,
    stackSize: Int,
    dragHandleModifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme

    SelectableCard(
        isSelecting = isSelecting,
        isSelected = isSelected,
        onClick = onClick,
        onToggleSelection = onToggleSelection,
        modifier = Modifier
            .padding(CUE_PADDING)
            .fillMaxWidth(),
        isHighlighted = isActive || isSelected,
        shadowElevation = if (isDragging) 6.dp else 0.dp,
        stackSize = stackSize,
    ) {
        Row(
            modifier = Modifier
                .alpha(if (isRepeated == false && !isActive && !isSelecting) NOT_REPEATED_ALPHA else 1f)
                .padding(start = 3.dp, top = 10.dp, end = if (isSelecting) 9.dp else 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DragHandle(modifier = dragHandleModifier, isVisible = !isSelecting || isSelected)
            TempoCell(
                tempoCurve = cue.tempoCurve(tempoOffset),
                tempoRange = tempoRange,
                isActive = isActive,
                modifier = Modifier.padding(start = 3.dp, end = 12.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cueDisplayName(cue.name, index),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isRepeated == true) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = stringResource(Res.string.edit_click_track_repeated_cue),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = cue.description(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TempoText(
                text = cue.tempoText(tempoOffset),
                modifier = Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            )
            if (isSelecting) {
                SelectionMark(isSelected = isSelected, stackSize = stackSize, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun TempoCell(tempoCurve: TempoCurve, tempoRange: IntRange, isActive: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val fillColor = colors.primary.copy(alpha = if (isActive) 1f else 0.3f)

    Canvas(
        modifier = modifier
            .size(width = 32.dp, height = 44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.controlContainer),
    ) {
        val fill = tempoFillPath(
            left = 0f,
            right = size.width,
            startTop = size.height * (1f - tempoFillLevel(tempoCurve.start.value, tempoRange)),
            endTop = size.height * (1f - tempoFillLevel(tempoCurve.end.value, tempoRange)),
            bottom = size.height,
        )
        drawPath(path = fill, color = fillColor)
    }
}

@Composable
private fun CuePanel(
    viewModel: EditClickTrackViewModel,
    state: EditClickTrackState,
    editorStates: CueEditorStates,
    onRemoved: () -> Unit,
    hasUndo: Boolean,
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
) {
    val (id, cue) = state.selectedCue ?: return
    val index = state.selectedCueIndex
    var isConfirmingDeletion by rememberSaveable(id) { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CuePanelHeader(
            index = index,
            count = state.cues.size,
            onSelect = { viewModel.onCueSelect(state.cues[it].id) },
        )

        key(id) {
            CueEditor(
                cue = cue,
                onNameChange = { viewModel.onCueNameChange(id, it) },
                onBpmChange = { viewModel.onCueBpmChange(id, it) },
                onEndBpmChange = { viewModel.onCueEndBpmChange(id, it) },
                onGradualTempoToggle = { viewModel.onCueGradualTempoToggle(id) },
                onTimeSignatureChange = { viewModel.onCueTimeSignatureChange(id, it) },
                onPatternChange = { viewModel.onCuePatternChange(id, it) },
                onVampChange = { viewModel.onCueVampChange(id, it) },
                onDurationChange = { viewModel.onCueDurationChange(id, it) },
                onDurationTypeChange = { viewModel.onCueDurationTypeChange(id, it) },
                editorStates = editorStates,
                scrollState = scrollState,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hasUndo) {
                UndoButton(canUndo = viewModel.canUndoInCueSheet, onClick = viewModel::onCueSheetUndoClick)
            }
            WideButton(
                icon = Icons.Default.ContentCopy,
                text = stringResource(Res.string.edit_click_track_duplicate_cue),
                onClick = { viewModel.onCueDuplicate(id) },
                height = 48.dp,
                modifier = Modifier.weight(1f),
            )
            WideButton(
                icon = Icons.Default.Delete,
                text = stringResource(Res.string.edit_click_track_delete_cue),
                onClick = { isConfirmingDeletion = true },
                height = 48.dp,
                enabled = state.cues.size > 1,
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (isConfirmingDeletion) {
        DeleteConfirmationDialog(
            title = stringResource(Res.string.delete_confirmation, cueDisplayName(cue.name, index)),
            onConfirm = {
                onRemoved()
                viewModel.onCueRemove(id)
            },
            onDismiss = { isConfirmingDeletion = false },
        )
    }
}

@Composable
private fun CuePanelHeader(index: Int, count: Int, onSelect: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelect(index - 1) }, enabled = index > 0) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.play_click_track_previous_cue),
            )
        }
        Text(
            text = stringResource(Res.string.play_click_track_cue_position, index + 1, count),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = { onSelect(index + 1) }, enabled = index < count - 1) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(Res.string.play_click_track_next_cue),
            )
        }
    }
}

@Composable
private fun WideButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.controlContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(
            text = text,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val NUMBER_OF_ITEMS_BEFORE_CUES = 4
private val TEMPO_OFFSET_RANGE = -998..998
private val CUE_PADDING = 4.dp
private const val NOT_REPEATED_ALPHA = 0.45f

private val LONG_NAMES_CLICK_TRACK = PREVIEW_CLICK_TRACK_1.value.let { clickTrack ->
    clickTrack.copy(
        name = "Grieg – In the Hall of the Mountain King",
        cues = clickTrack.cues.map { it.copy(name = "Second verse – drums drop out, bass keeps going") },
    )
}

private fun previewViewModel(
    selectedCueIndices: Set<Int> = emptySet(),
    clickTrack: ClickTrack = PREVIEW_CLICK_TRACK_1.value,
    openedCueIndex: Int = 0,
): EditClickTrackViewModel = object : EditClickTrackViewModel {
    override val state: StateFlow<EditClickTrackState?> = MutableStateFlow(
        clickTrack.toEditState().let { it.copy(selectedCueId = it.cues[openedCueIndex].id) },
    )

    override val canUndo: StateFlow<Boolean> = MutableStateFlow(true)

    override val canUndoInCueSheet: StateFlow<Boolean> = MutableStateFlow(true)

    override val removedCues: StateFlow<RemovedCues?> = MutableStateFlow(null)

    override val selectionIds: StateFlow<Set<String>> = MutableStateFlow(
        state.value?.cues.orEmpty().filterIndexed { index, _ -> index in selectedCueIndices }.map { it.id }.toSet(),
    )

    override val stackLeadId: StateFlow<String?> = MutableStateFlow(null)

    override val isLeaveConfirmationShown: StateFlow<Boolean> = MutableStateFlow(false)

    override fun onBackClick() = Unit

    override fun onDoneClick() = Unit

    override fun onLeaveSave() = Unit

    override fun onLeaveDiscard() = Unit

    override fun onLeaveCancel() = Unit

    override fun onUndoClick() = Unit

    override fun onCueSheetOpened() = Unit

    override fun onCueSheetUndoClick() = Unit

    override fun onRemovedMessageDismiss() = Unit

    override fun onNameChange(name: String) = Unit

    override fun onTempoOffsetChange(offset: BeatsPerMinuteOffset) = Unit

    override fun onLoopChange(isLooped: Boolean) = Unit

    override fun onSectionChange(section: CueSection) = Unit

    override fun onAddCueClick() = Unit

    override fun onCueSelect(id: String) = Unit

    override fun onCueRemove(id: String) = Unit

    override fun onCueSelectionToggle(id: String) = Unit

    override fun onSelectionToggleAll() = Unit

    override fun onSelectionClose() = Unit

    override fun onSelectionRemove() = Unit

    override fun onCueDuplicate(id: String) = Unit

    override fun onCueNameChange(id: String, name: String) = Unit

    override fun onCueBpmChange(id: String, bpm: BeatsPerMinute) = Unit

    override fun onCueEndBpmChange(id: String, endBpm: BeatsPerMinute) = Unit

    override fun onCueGradualTempoToggle(id: String) = Unit

    override fun onCueTimeSignatureChange(id: String, timeSignature: TimeSignature) = Unit

    override fun onCueDurationChange(id: String, duration: CueDuration) = Unit

    override fun onCueDurationTypeChange(id: String, durationType: CueDuration.Type) = Unit

    override fun onCuePatternChange(id: String, pattern: NotePattern) = Unit

    override fun onCueVampChange(id: String, isVamp: Boolean) = Unit

    override fun onItemMoveStarted(id: String) = Unit

    override fun onItemMove(from: Int, to: Int) = Unit

    override fun onItemMoveFinished() = Unit
}

@Preview
@Composable
fun EditClickTrackScreenPreview() = ClickTrackTheme {
    EditClickTrackScreenView(viewModel = remember { previewViewModel() })
}

@Preview
@Composable
fun RepeatingEditClickTrackScreenPreview() = ClickTrackTheme {
    EditClickTrackScreenView(
        viewModel = remember { previewViewModel(clickTrack = PREVIEW_CLICK_TRACK_1.value.copy(section = CueSection(1, 2))) },
    )
}

@Preview
@Composable
fun SelectingEditClickTrackScreenPreview() = ClickTrackTheme {
    EditClickTrackScreenView(viewModel = remember { previewViewModel(selectedCueIndices = setOf(1, 2)) })
}

@Preview
@Composable
fun LongNamesEditClickTrackScreenPreview() = ClickTrackTheme {
    EditClickTrackScreenView(viewModel = remember { previewViewModel(clickTrack = LONG_NAMES_CLICK_TRACK) })
}

@Preview
@Composable
fun GradualTempoEditClickTrackScreenPreview() = ClickTrackTheme {
    EditClickTrackScreenView(
        viewModel = remember { previewViewModel(clickTrack = PREVIEW_GRADUAL_TEMPO_CLICK_TRACK.value, openedCueIndex = 1) },
    )
}

@Preview
@Composable
fun EditCuePreview() = CuePanelPreview(previewViewModel())

@Preview
@Composable
fun GradualTempoEditCuePreview() =
    CuePanelPreview(previewViewModel(clickTrack = PREVIEW_GRADUAL_TEMPO_CLICK_TRACK.value, openedCueIndex = 1))

@Preview
@Composable
fun LongNameEditCuePreview() = CuePanelPreview(previewViewModel(clickTrack = LONG_NAMES_CLICK_TRACK))

@Composable
private fun CuePanelPreview(viewModel: EditClickTrackViewModel) = ClickTrackTheme {
    val scrollState = rememberScrollState()

    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        CuePanel(
            viewModel = viewModel,
            state = checkNotNull(viewModel.state.value),
            editorStates = remember { CueEditorStates() },
            onRemoved = {},
            hasUndo = true,
            scrollState = scrollState,
            modifier = Modifier
                .verticalScroll(scrollState)
                .padding(20.dp),
        )
    }
}
