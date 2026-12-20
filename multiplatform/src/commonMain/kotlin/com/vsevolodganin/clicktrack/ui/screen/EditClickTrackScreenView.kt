package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_duplicate
import clicktrack.multiplatform.generated.resources.cue_length
import clicktrack.multiplatform.generated.resources.cue_name_hint
import clicktrack.multiplatform.generated.resources.cue_summary_beats
import clicktrack.multiplatform.generated.resources.cue_summary_measures
import clicktrack.multiplatform.generated.resources.cue_tempo
import clicktrack.multiplatform.generated.resources.cue_unnamed
import clicktrack.multiplatform.generated.resources.edit_click_track_add_cue
import clicktrack.multiplatform.generated.resources.edit_click_track_cue_count
import clicktrack.multiplatform.generated.resources.edit_click_track_decrease_tempo_offset
import clicktrack.multiplatform.generated.resources.edit_click_track_increase_tempo_offset
import clicktrack.multiplatform.generated.resources.edit_click_track_loop
import clicktrack.multiplatform.generated.resources.edit_click_track_screen_title
import clicktrack.multiplatform.generated.resources.edit_click_track_tempo_diff
import clicktrack.multiplatform.generated.resources.edit_click_track_tempo_map
import clicktrack.multiplatform.generated.resources.edit_click_track_tempo_map_hint
import clicktrack.multiplatform.generated.resources.edit_click_track_title_hint
import clicktrack.multiplatform.generated.resources.general_delete
import clicktrack.multiplatform.generated.resources.metronome_decrease_bpm
import clicktrack.multiplatform.generated.resources.metronome_increase_bpm
import clicktrack.multiplatform.generated.resources.metronome_subdivision
import clicktrack.multiplatform.generated.resources.metronome_time_signature
import com.vsevolodganin.clicktrack.edit.EditClickTrackState
import com.vsevolodganin.clicktrack.edit.EditClickTrackViewModel
import com.vsevolodganin.clicktrack.edit.EditCueState
import com.vsevolodganin.clicktrack.edit.durationAsTime
import com.vsevolodganin.clicktrack.edit.toEditState
import com.vsevolodganin.clicktrack.edit.totalDuration
import com.vsevolodganin.clicktrack.model.BeatsPerMinute
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.model.Cue
import com.vsevolodganin.clicktrack.model.CueDuration
import com.vsevolodganin.clicktrack.model.NotePattern
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.piece.BpmInputField
import com.vsevolodganin.clicktrack.ui.piece.CueDurationView
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.DragHandle
import com.vsevolodganin.clicktrack.ui.piece.SubdivisionsChooser
import com.vsevolodganin.clicktrack.ui.piece.TimeSignatureView
import com.vsevolodganin.clicktrack.ui.piece.subdivisionIcon
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import com.vsevolodganin.clicktrack.utils.compose.withFabPadding
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun EditClickTrackScreenView(viewModel: EditClickTrackViewModel, modifier: Modifier = Modifier) {
    EditClickTrackScreenView(viewModel = viewModel, initiallyExpandedCueId = null, modifier = modifier)
}

@Composable
private fun EditClickTrackScreenView(viewModel: EditClickTrackViewModel, initiallyExpandedCueId: String?, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    var expandedCueId by rememberSaveable { mutableStateOf(initiallyExpandedCueId) }

    ExpandAddedCues(
        cueIds = state?.cues?.map(EditCueState::id),
        listState = listState,
        onExpand = { expandedCueId = it },
    )

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(stringResource(Res.string.edit_click_track_screen_title)) },
                actions = {
                    if (state?.showForwardButton == true) {
                        IconButton(onClick = viewModel::onForwardClick) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null)
                        }
                    }
                },
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::onAddNewCueClick,
                text = { Text(stringResource(Res.string.edit_click_track_add_cue)) },
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            state = state ?: return@Scaffold,
            listState = listState,
            paddingValues = paddingValues,
            expandedCueId = expandedCueId,
            onExpandedCueChange = { expandedCueId = it },
        )
    }
}

@Composable
private fun ExpandAddedCues(cueIds: List<String>?, listState: LazyListState, onExpand: (String) -> Unit) {
    var knownCueIds by remember { mutableStateOf<List<String>?>(null) }
    val currentOnExpand by rememberUpdatedState(onExpand)

    LaunchedEffect(cueIds) {
        val known = knownCueIds
        knownCueIds = cueIds
        if (known == null || cueIds == null) return@LaunchedEffect
        val addedIndex = cueIds.indexOfFirst { it !in known }
        if (addedIndex < 0) return@LaunchedEffect
        currentOnExpand(cueIds[addedIndex])
        listState.animateScrollToItem(NON_CUE_ITEM_COUNT + addedIndex)
    }
}

@Composable
private fun Content(
    viewModel: EditClickTrackViewModel,
    state: EditClickTrackState,
    listState: LazyListState,
    paddingValues: PaddingValues,
    expandedCueId: String?,
    onExpandedCueChange: (String?) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val reorderableLazyColumnState = rememberReorderableLazyListState(listState) { from, to ->
        viewModel.onItemMove(from.index - NON_CUE_ITEM_COUNT, to.index - NON_CUE_ITEM_COUNT)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = paddingValues.withFabPadding(),
    ) {
        stickyHeader {
            Surface {
                TextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(text = stringResource(Res.string.edit_click_track_title_hint)) },
                    textStyle = MaterialTheme.typography.headlineSmall,
                )
            }
        }

        item {
            TrackSummaryRow(
                state = state,
                onLoopChange = viewModel::onLoopChange,
                onTempoOffsetChange = viewModel::onTempoOffsetChange,
            )
        }

        item {
            TempoMapSection(
                state = state,
                expandedCueId = expandedCueId,
                onCueClick = { index ->
                    onExpandedCueChange(state.cues[index].id)
                    coroutineScope.launch { listState.animateScrollToItem(NON_CUE_ITEM_COUNT + index) }
                },
            )
        }

        itemsIndexed(items = state.cues, key = { _, cue -> cue.id }) { index, cue ->
            ReorderableItem(state = reorderableLazyColumnState, key = cue.id) {
                CueListItem(
                    viewModel = viewModel,
                    cue = cue,
                    index = index,
                    tempoOffset = state.tempoOffset,
                    isExpanded = cue.id == expandedCueId,
                    onExpandedChange = { expanded -> onExpandedCueChange(if (expanded) cue.id else null) },
                )
            }
        }
    }
}

@Composable
private fun TrackSummaryRow(state: EditClickTrackState, onLoopChange: (Boolean) -> Unit, onTempoOffsetChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = state.totalDuration.toClockString(),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = pluralStringResource(Res.plurals.edit_click_track_cue_count, state.cues.size, state.cues.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        FilterChip(
            selected = state.loop,
            onClick = { onLoopChange(!state.loop) },
            label = { Text(stringResource(Res.string.edit_click_track_loop)) },
            leadingIcon = { Icon(imageVector = Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            ),
            border = null,
        )

        TempoOffsetStepper(
            offset = state.tempoOffset,
            onOffsetChange = onTempoOffsetChange,
        )
    }
}

@Composable
private fun TempoOffsetStepper(offset: BeatsPerMinuteOffset, onOffsetChange: (Int) -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onOffsetChange((offset.value - 1).coerceIn(TEMPO_OFFSET_RANGE)) },
                enabled = offset.value > TEMPO_OFFSET_RANGE.first,
                modifier = Modifier.size(width = 40.dp, height = 32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = stringResource(Res.string.edit_click_track_decrease_tempo_offset),
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = stringResource(Res.string.edit_click_track_tempo_diff, offset.signSymbol(), abs(offset.value)),
                style = MaterialTheme.typography.labelLarge,
            )
            IconButton(
                onClick = { onOffsetChange((offset.value + 1).coerceIn(TEMPO_OFFSET_RANGE)) },
                enabled = offset.value < TEMPO_OFFSET_RANGE.last,
                modifier = Modifier.size(width = 40.dp, height = 32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.edit_click_track_increase_tempo_offset),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TempoMapSection(state: EditClickTrackState, expandedCueId: String?, onCueClick: (Int) -> Unit) {
    val durations = state.cues.map { it.durationAsTime(state.tempoOffset) }
    val tempos = state.cues.map { (it.bpm.bpm + state.tempoOffset) }
    val selectedIndex = state.cues.indexOfFirst { it.id == expandedCueId }
    val colors = tempoMapColors()
    val tempoMapDescription = stringResource(Res.string.edit_click_track_tempo_map)
    val currentOnCueClick by rememberUpdatedState(onCueClick)

    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        SectionLabel(
            text = stringResource(Res.string.edit_click_track_tempo_map),
            hint = stringResource(Res.string.edit_click_track_tempo_map_hint),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .semantics { contentDescription = tempoMapDescription }
                .pointerInput(durations) {
                    detectTapGestures { position ->
                        val index = tempoMapBarIndexAt(durations, position.x, size.width.toFloat(), 2.dp.toPx())
                        if (index != null) currentOnCueClick(index)
                    }
                },
        ) {
            val bars = tempoMapBars(durations, tempos, size, 2.dp.toPx())
            val cornerRadius = CornerRadius(3.dp.toPx())
            bars.forEachIndexed { index, (topLeft, barSize) ->
                drawRoundRect(
                    color = if (index == selectedIndex) colors.selected else colors.base,
                    topLeft = topLeft,
                    size = barSize,
                    cornerRadius = cornerRadius,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = Duration.ZERO.toClockString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = state.totalDuration.toClockString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private class TempoMapColors(val base: Color, val selected: Color)

@Composable
private fun tempoMapColors(): TempoMapColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    return TempoMapColors(
        base = scheme.onSurface.copy(alpha = if (isDark) 0.2f else 0.14f),
        selected = if (isDark) lerp(scheme.primary, Color.White, 0.35f) else scheme.primary,
    )
}

private fun tempoMapBars(
    durations: List<Duration>,
    tempos: List<BeatsPerMinute>,
    size: Size,
    preferredGap: Float,
): List<Pair<Offset, Size>> {
    val totalMillis = durations.sumOf { it.inWholeMilliseconds }.toFloat()
    if (durations.isEmpty() || totalMillis <= 0f) return emptyList()
    val gap = tempoMapGap(durations.size, size.width, preferredGap)
    val usableWidth = size.width - gap * (durations.size - 1)
    var x = 0f
    return durations.zip(tempos) { duration, tempo ->
        val width = usableWidth * duration.inWholeMilliseconds / totalMillis
        val height = size.height * tempo.tempoMapHeightFraction()
        (Offset(x, size.height - height) to Size(width, height)).also { x += width + gap }
    }
}

private fun tempoMapBarIndexAt(durations: List<Duration>, x: Float, width: Float, preferredGap: Float): Int? {
    val totalMillis = durations.sumOf { it.inWholeMilliseconds }.toFloat()
    if (durations.isEmpty() || totalMillis <= 0f) return null
    val gap = tempoMapGap(durations.size, width, preferredGap)
    val usableWidth = width - gap * (durations.size - 1)
    var end = 0f
    durations.forEachIndexed { index, duration ->
        end += usableWidth * duration.inWholeMilliseconds / totalMillis + gap
        if (x < end) return index
    }
    return durations.lastIndex
}

private fun tempoMapGap(barCount: Int, width: Float, preferredGap: Float): Float {
    return if (preferredGap * 3 * barCount > width) 0f else preferredGap
}

private fun BeatsPerMinute.tempoMapHeightFraction(): Float {
    val normalized = ((value - LOWEST_DRAWN_BPM) / (HIGHEST_DRAWN_BPM - LOWEST_DRAWN_BPM)).coerceIn(0f, 1f)
    return MIN_HEIGHT_FRACTION + (1f - MIN_HEIGHT_FRACTION) * normalized
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.CueListItem(
    viewModel: EditClickTrackViewModel,
    cue: EditCueState,
    index: Int,
    tempoOffset: BeatsPerMinuteOffset,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    SwipeToDelete(
        onDeleted = { viewModel.onCueRemove(index) },
        contentPadding = 8.dp,
    ) {
        val containerColor by animateColorAsState(
            if (isExpanded) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        )
        Card(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
        ) {
            CueHeader(
                cue = cue,
                tempoOffset = tempoOffset,
                isExpanded = isExpanded,
                onClick = { onExpandedChange(!isExpanded) },
                dragHandleModifier = Modifier.draggableHandle(onDragStopped = { viewModel.onItemMoveFinished() }),
            )

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                CueEditor(
                    cue = cue,
                    onNameChange = { viewModel.onCueNameChange(index, it) },
                    onBpmChange = { viewModel.onCueBpmChange(index, it) },
                    onTimeSignatureChange = { viewModel.onCueTimeSignatureChange(index, it) },
                    onDurationChange = { viewModel.onCueDurationChange(index, it) },
                    onDurationTypeChange = { viewModel.onCueDurationTypeChange(index, it) },
                    onPatternChange = { viewModel.onCuePatternChange(index, it) },
                    onDuplicate = { viewModel.onCueDuplicate(index) },
                    onDelete = { viewModel.onCueRemove(index) },
                )
            }
        }
    }
}

@Composable
private fun CueHeader(
    cue: EditCueState,
    tempoOffset: BeatsPerMinuteOffset,
    isExpanded: Boolean,
    onClick: () -> Unit,
    dragHandleModifier: Modifier,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DragHandle(modifier = dragHandleModifier)

        Text(
            text = cue.displayPosition,
            style = MaterialTheme.typography.titleLarge,
            color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cue.name.ifBlank { stringResource(Res.string.cue_unnamed, cue.displayPosition) },
                style = MaterialTheme.typography.titleMedium,
                color = if (cue.name.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${cue.timeSignature.noteCount}/${cue.timeSignature.noteValue} · ${cue.durationSummary()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                val icon = subdivisionIcon(cue.pattern, cue.timeSignature)
                if (icon != null) {
                    Icon(
                        painter = painterResource(icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = (cue.bpm.bpm + tempoOffset).value.toString(),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = cue.durationAsTime(tempoOffset).toClockString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EditCueState.durationSummary(): String = when (activeDurationType) {
    CueDuration.Type.BEATS -> pluralStringResource(Res.plurals.cue_summary_beats, beats.value, beats.value)
    CueDuration.Type.MEASURES -> pluralStringResource(Res.plurals.cue_summary_measures, measures.value, measures.value)
    CueDuration.Type.TIME -> time.value.toClockString()
}

@Composable
private fun CueEditor(
    cue: EditCueState,
    onNameChange: (String) -> Unit,
    onBpmChange: (Int) -> Unit,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onDurationChange: (CueDuration) -> Unit,
    onDurationTypeChange: (CueDuration.Type) -> Unit,
    onPatternChange: (NotePattern) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextField(
            value = cue.name,
            onValueChange = onNameChange,
            placeholder = { Text(stringResource(Res.string.cue_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(Res.string.cue_tempo))
            TempoStepper(
                bpm = cue.bpm,
                isError = EditCueState.Error.BPM in cue.errors,
                onBpmChange = onBpmChange,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(Res.string.metronome_time_signature))
            TimeSignatureChooser(
                value = cue.timeSignature,
                onValueChange = onTimeSignatureChange,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(Res.string.cue_length))
            CueDurationView(
                value = cue.duration,
                onValueChange = onDurationChange,
                onTypeChange = onDurationTypeChange,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel(stringResource(Res.string.metronome_subdivision))
            SubdivisionsChooser(
                pattern = cue.pattern,
                timeSignature = cue.timeSignature,
                onSubdivisionChoose = onPatternChange,
            )
        }

        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDuplicate) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.cue_duplicate))
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDelete) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.general_delete))
                }
            }
        }
    }
}

@Composable
private fun TempoStepper(bpm: Int, isError: Boolean, onBpmChange: (Int) -> Unit) {
    val range = BeatsPerMinute.VALID_TEMPO_RANGE
    val step: (Int) -> Unit = { delta -> onBpmChange((bpm + delta).coerceIn(range)) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TempoStepButton(
                onClick = { step(-1) },
                enabled = bpm > range.first,
                contentDescription = stringResource(Res.string.metronome_decrease_bpm),
                icon = Icons.Default.Remove,
            )
            ProvideTextStyle(MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center)) {
                BpmInputField(
                    value = bpm,
                    onValueChange = onBpmChange,
                    isError = isError,
                    modifier = Modifier.weight(1f),
                )
            }
            TempoStepButton(
                onClick = { step(1) },
                enabled = bpm < range.last,
                contentDescription = stringResource(Res.string.metronome_increase_bpm),
                icon = Icons.Default.Add,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            for (delta in TEMPO_QUICK_STEPS) {
                StepChip(
                    text = if (delta > 0) "+$delta" else "−${abs(delta)}",
                    onClick = { step(delta) },
                )
            }
        }
    }
}

@Composable
private fun TempoStepButton(
    onClick: () -> Unit,
    enabled: Boolean,
    contentDescription: String,
    icon: ImageVector,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(56.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

@Composable
private fun StepChip(text: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun TimeSignatureChooser(value: TimeSignature, onValueChange: (TimeSignature) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (preset in TIME_SIGNATURE_PRESETS) {
            FilterChip(
                selected = preset == value,
                onClick = { onValueChange(preset) },
                label = { Text("${preset.noteCount}/${preset.noteValue}") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                border = null,
            )
        }
        TimeSignatureView(
            value = value,
            onValueChange = onValueChange,
        )
    }
}

private fun BeatsPerMinuteOffset.signSymbol(): String = when {
    value > 0 -> "+"
    value < 0 -> "−"
    else -> "±"
}

private fun Duration.toClockString(): String {
    val totalSeconds = inWholeSeconds
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${seconds.toString().padStart(2, '0')}"
    }
}

private const val NON_CUE_ITEM_COUNT = 3
private const val LOWEST_DRAWN_BPM = 40f
private const val HIGHEST_DRAWN_BPM = 200f
private const val MIN_HEIGHT_FRACTION = 0.16f
private val TEMPO_OFFSET_RANGE = -20..20
private val TEMPO_QUICK_STEPS = listOf(-5, 5)
private val TIME_SIGNATURE_PRESETS = listOf(
    TimeSignature(2, 4),
    TimeSignature(3, 4),
    TimeSignature(4, 4),
    TimeSignature(5, 4),
    TimeSignature(6, 8),
    TimeSignature(7, 8),
)

private val PREVIEW_EDIT_CLICK_TRACK = ClickTrackWithDatabaseId(
    id = ClickTrackId.Database(1),
    value = ClickTrack(
        name = "Opener",
        cues = listOf(
            Cue(name = "Count-in", bpm = 92.bpm, timeSignature = TimeSignature(4, 4), duration = CueDuration.Measures(2)),
            Cue(
                name = "Verse",
                bpm = 96.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Measures(16),
                pattern = NotePattern.STRAIGHT_X2,
            ),
            Cue(
                name = "Pre-chorus",
                bpm = 104.bpm,
                timeSignature = TimeSignature(6, 8),
                duration = CueDuration.Measures(8),
                pattern = NotePattern.TRIPLET_X1,
            ),
            Cue(
                name = "Chorus",
                bpm = 128.bpm,
                timeSignature = TimeSignature(4, 4),
                duration = CueDuration.Measures(16),
                pattern = NotePattern.STRAIGHT_X4,
            ),
            Cue(name = null, bpm = 84.bpm, timeSignature = TimeSignature(3, 4), duration = CueDuration.Time(24.seconds)),
        ),
        loop = true,
    ),
)

@Preview
@Composable
fun EditClickTrackScreenPreview() = ClickTrackTheme {
    val state = remember { PREVIEW_EDIT_CLICK_TRACK.toEditState(showForwardButton = true) }
    EditClickTrackScreenView(
        viewModel = object : EditClickTrackViewModel {
            override val state: StateFlow<EditClickTrackState?> = MutableStateFlow(state)

            override fun onBackClick() = Unit

            override fun onForwardClick() = Unit

            override fun onNameChange(name: String) = Unit

            override fun onLoopChange(loop: Boolean) = Unit

            override fun onTempoOffsetChange(offset: Int) = Unit

            override fun onAddNewCueClick() = Unit

            override fun onCueRemove(index: Int) = Unit

            override fun onCueDuplicate(index: Int) = Unit

            override fun onCueNameChange(index: Int, name: String) = Unit

            override fun onCueBpmChange(index: Int, bpm: Int) = Unit

            override fun onCueTimeSignatureChange(index: Int, timeSignature: TimeSignature) = Unit

            override fun onCueDurationChange(index: Int, duration: CueDuration) = Unit

            override fun onCueDurationTypeChange(index: Int, durationType: CueDuration.Type) = Unit

            override fun onCuePatternChange(index: Int, pattern: NotePattern) = Unit

            override fun onItemMove(from: Int, to: Int) = Unit

            override fun onItemMoveFinished() = Unit
        },
        initiallyExpandedCueId = state.cues[1].id,
    )
}
