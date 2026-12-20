package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.sound_library_add
import clicktrack.multiplatform.generated.resources.sound_library_builtin_header
import clicktrack.multiplatform.generated.resources.sound_library_delete
import clicktrack.multiplatform.generated.resources.sound_library_edit
import clicktrack.multiplatform.generated.resources.sound_library_editor_placeholder
import clicktrack.multiplatform.generated.resources.sound_library_empty_body
import clicktrack.multiplatform.generated.resources.sound_library_empty_title
import clicktrack.multiplatform.generated.resources.sound_library_error_strong
import clicktrack.multiplatform.generated.resources.sound_library_error_weak
import clicktrack.multiplatform.generated.resources.sound_library_missing_file
import clicktrack.multiplatform.generated.resources.sound_library_more_options
import clicktrack.multiplatform.generated.resources.sound_library_no_file
import clicktrack.multiplatform.generated.resources.sound_library_pick_again
import clicktrack.multiplatform.generated.resources.sound_library_preview_hint
import clicktrack.multiplatform.generated.resources.sound_library_removed
import clicktrack.multiplatform.generated.resources.sound_library_screen_title
import clicktrack.multiplatform.generated.resources.sound_library_strong_beat
import clicktrack.multiplatform.generated.resources.sound_library_strong_beat_slot
import clicktrack.multiplatform.generated.resources.sound_library_swipe_hint
import clicktrack.multiplatform.generated.resources.sound_library_undo
import clicktrack.multiplatform.generated.resources.sound_library_untitled
import clicktrack.multiplatform.generated.resources.sound_library_user_header
import clicktrack.multiplatform.generated.resources.sound_library_weak_beat
import clicktrack.multiplatform.generated.resources.sound_library_weak_beat_slot
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.TimeSignature
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.soundlibrary.BuiltinSoundsItem
import com.vsevolodganin.clicktrack.soundlibrary.SoundEditorState
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryState
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryViewModel
import com.vsevolodganin.clicktrack.soundlibrary.SoundSlot
import com.vsevolodganin.clicktrack.soundlibrary.UserSoundsItem
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.BeatDots
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.PreviewButton
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.SlotLabel
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.SoundEditorActions
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.SoundEditorView
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.SoundWaveform
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.displayName
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.icon
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.rememberActiveBeat
import com.vsevolodganin.clicktrack.ui.piece.soundlibrary.slotColor
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private val TWO_PANE_MIN_WIDTH = 600.dp
private val CARD_SHAPE = RoundedCornerShape(16.dp)
private val SLOT_SHAPE = RoundedCornerShape(12.dp)

@Composable
fun SoundLibraryScreenView(viewModel: SoundLibraryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= TWO_PANE_MIN_WIDTH && maxWidth > maxHeight
        val snackbarHostState = remember { SnackbarHostState() }

        Scaffold(
            topBar = {
                DarkTopAppBarWithBack(
                    onBackClick = viewModel::onBackClick,
                    title = { Text(stringResource(Res.string.sound_library_screen_title)) },
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButtonPosition = if (isTwoPane) FabPosition.Start else FabPosition.Center,
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = viewModel::onAddNewClick,
                    text = { Text(stringResource(Res.string.sound_library_add)) },
                    icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                    shape = RoundedCornerShape(28.dp),
                )
            },
        ) { paddingValues ->
            val currentState = state ?: return@Scaffold
            RemovedItemSnackbar(viewModel, currentState, snackbarHostState)

            if (isTwoPane) {
                Row(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                    Library(viewModel = viewModel, state = currentState, modifier = Modifier.weight(1f))
                    VerticalDivider()
                    EditorPane(viewModel = viewModel, state = currentState, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Library(viewModel = viewModel, state = currentState, modifier = Modifier.padding(paddingValues))
                EditorSheet(viewModel = viewModel, state = currentState)
            }
        }
    }
}

@Composable
private fun RemovedItemSnackbar(viewModel: SoundLibraryViewModel, state: SoundLibraryState, snackbarHostState: SnackbarHostState) {
    val removed = state.removedItem ?: return
    LaunchedEffect(removed) {
        val name = removed.name ?: getString(Res.string.sound_library_untitled)
        val result = snackbarHostState.showSnackbar(
            message = getString(Res.string.sound_library_removed, name),
            actionLabel = getString(Res.string.sound_library_undo),
            duration = SnackbarDuration.Short,
        )
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.onUndoRemove()
            SnackbarResult.Dismissed -> viewModel.onRemovedMessageDismiss()
        }
    }
}

@Composable
private fun Library(viewModel: SoundLibraryViewModel, state: SoundLibraryState, modifier: Modifier = Modifier) {
    val beatCount = state.previewTimeSignature.noteCount

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        fullWidthItem(key = "preview_hint") {
            PreviewHint(state)
        }
        fullWidthItem(key = "builtin_header") {
            SectionHeader(text = stringResource(Res.string.sound_library_builtin_header))
        }
        items(items = state.builtinItems, key = { "builtin_${it.data.storageKey}" }) { item ->
            val activeBeat by rememberActiveBeat(
                progress = state.previewProgress.takeIf { item.isPlaying },
                bpm = state.previewBpm,
                beatCount = beatCount,
            )
            BuiltinTile(
                item = item,
                beatCount = beatCount,
                activeBeat = activeBeat.takeIf { item.isPlaying },
                onClick = { viewModel.onItemClick(item.id) },
                onPreviewToggle = { viewModel.onItemPreviewToggle(item.id) },
            )
        }
        fullWidthItem(key = "user_header") {
            SectionHeader(
                text = stringResource(Res.string.sound_library_user_header),
                hint = if (state.userItems.isNotEmpty()) stringResource(Res.string.sound_library_swipe_hint) else null,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        if (state.userItems.isEmpty()) {
            fullWidthItem(key = "empty") {
                EmptyUserSounds()
            }
        } else {
            items(
                items = state.userItems,
                key = { "user_${it.id.value}" },
                span = { GridItemSpan(maxLineSpan) },
            ) { item ->
                val activeBeat by rememberActiveBeat(
                    progress = state.previewProgress.takeIf { item.isPlaying },
                    bpm = state.previewBpm,
                    beatCount = beatCount,
                )
                SwipeToDelete(onDeleted = { viewModel.onItemRemove(item.id) }) {
                    UserSoundsCard(
                        item = item,
                        beatCount = beatCount,
                        activeBeat = activeBeat.takeIf { item.isPlaying },
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun PreviewHint(state: SoundLibraryState) {
    val timeSignature = "${state.previewTimeSignature.noteCount}/${state.previewTimeSignature.noteValue}"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(Res.string.sound_library_preview_hint, state.previewBpm.value.toString(), timeSignature),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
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
private fun cardColor(selected: Boolean): Color {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f).compositeOver(base) else base
}

@Composable
private fun cardBorder(selected: Boolean): BorderStroke {
    return if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun BuiltinTile(
    item: BuiltinSoundsItem,
    beatCount: Int,
    activeBeat: Int?,
    onClick: () -> Unit,
    onPreviewToggle: () -> Unit,
) {
    val name = stringResource(item.data.nameResource)
    Surface(
        shape = CARD_SHAPE,
        color = cardColor(item.selected),
        border = cardBorder(item.selected),
    ) {
        Box(
            modifier = Modifier
                .selectable(selected = item.selected, role = Role.RadioButton, onClick = onClick)
                .fillMaxWidth()
                .height(124.dp)
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.Top) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (item.selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (item.selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(imageVector = item.data.icon, contentDescription = null, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (item.selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 48.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                BeatDots(beatCount = beatCount, activeBeat = activeBeat)
            }
            PreviewButton(
                isPlaying = item.isPlaying,
                soundName = name,
                onClick = onPreviewToggle,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun UserSoundsCard(
    item: UserSoundsItem,
    beatCount: Int,
    activeBeat: Int?,
    viewModel: SoundLibraryViewModel,
) {
    val name = item.displayName()
    Surface(
        shape = CARD_SHAPE,
        color = cardColor(item.selected && !item.hasError),
        border = cardBorder(item.selected && !item.hasError),
    ) {
        Column(
            modifier = Modifier
                .selectable(selected = item.selected, role = Role.RadioButton, onClick = { viewModel.onItemClick(item.id) })
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when {
                        item.hasError -> Icons.Default.Error
                        item.selected -> Icons.Default.CheckCircle
                        else -> Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = null,
                    tint = when {
                        item.hasError -> MaterialTheme.colorScheme.error
                        item.selected -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BeatDots(beatCount = beatCount, activeBeat = activeBeat)
                }
                if (item.canPreview) {
                    PreviewButton(
                        isPlaying = item.isPlaying,
                        soundName = name,
                        onClick = { viewModel.onItemPreviewToggle(item.id) },
                    )
                }
                OverflowMenu(
                    soundName = name,
                    onEdit = { viewModel.onItemEdit(item.id) },
                    onRemove = { viewModel.onItemRemove(item.id) },
                )
            }

            Row(
                modifier = Modifier.padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClickSoundType.entries.forEach { type ->
                    SlotTile(
                        type = type,
                        slot = item.slot(type),
                        onClick = { viewModel.onItemSoundSelect(item.id, type) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item.firstBrokenSlot?.let { brokenSlot ->
                ErrorBanner(
                    type = brokenSlot,
                    onPickAgain = { viewModel.onItemSoundSelect(item.id, brokenSlot) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun OverflowMenu(soundName: String, onEdit: () -> Unit, onRemove: () -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.sound_library_more_options, soundName)
    Box {
        IconButton(
            onClick = { isExpanded = true },
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.sound_library_edit)) },
                onClick = {
                    isExpanded = false
                    onEdit()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.sound_library_delete)) },
                onClick = {
                    isExpanded = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun SlotTile(type: ClickSoundType, slot: SoundSlot, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val fileText = when {
        slot.hasError -> stringResource(Res.string.sound_library_missing_file)
        else -> slot.fileName ?: stringResource(Res.string.sound_library_no_file)
    }
    val description = stringResource(
        when (type) {
            ClickSoundType.STRONG -> Res.string.sound_library_strong_beat_slot
            ClickSoundType.WEAK -> Res.string.sound_library_weak_beat_slot
        },
        fileText,
    )
    Surface(
        onClick = onClick,
        shape = SLOT_SHAPE,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (slot.hasError) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier.semantics { contentDescription = description },
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SlotLabel(
                type = type,
                text = stringResource(
                    when (type) {
                        ClickSoundType.STRONG -> Res.string.sound_library_strong_beat
                        ClickSoundType.WEAK -> Res.string.sound_library_weak_beat
                    },
                ),
                hasError = slot.hasError,
            )
            Text(
                text = fileText,
                style = MaterialTheme.typography.bodySmall,
                color = if (slot.hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            SoundWaveform(
                peaks = if (slot.hasError) emptyList() else slot.waveform,
                volume = slot.volume,
                color = if (slot.hasError) MaterialTheme.colorScheme.error else slotColor(type),
                modifier = Modifier.fillMaxWidth().height(18.dp),
            )
        }
    }
}

@Composable
private fun ErrorBanner(type: ClickSoundType, onPickAgain: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = SLOT_SHAPE,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(
                    when (type) {
                        ClickSoundType.STRONG -> Res.string.sound_library_error_strong
                        ClickSoundType.WEAK -> Res.string.sound_library_error_weak
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onPickAgain,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
            ) {
                Text(stringResource(Res.string.sound_library_pick_again))
            }
        }
    }
}

@Composable
private fun EmptyUserSounds() {
    Surface(
        shape = CARD_SHAPE,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Text(text = stringResource(Res.string.sound_library_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(Res.string.sound_library_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorSheet(viewModel: SoundLibraryViewModel, state: SoundLibraryState) {
    val editor = state.editor ?: return
    val item = state.editedItem ?: return
    ModalBottomSheet(
        onDismissRequest = viewModel::onEditorDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        SoundEditorView(
            item = item,
            isNew = editor.isNew,
            actions = viewModel.editorActions(item.id),
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun EditorPane(viewModel: SoundLibraryViewModel, state: SoundLibraryState, modifier: Modifier = Modifier) {
    val editor = state.editor
    val item = state.editedItem
    Box(modifier = modifier) {
        if (editor != null && item != null) {
            SoundEditorView(
                item = item,
                isNew = editor.isNew,
                actions = viewModel.editorActions(item.id),
                modifier = Modifier.fillMaxSize().padding(top = 8.dp),
            )
        } else {
            Text(
                text = stringResource(Res.string.sound_library_editor_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
            )
        }
    }
}

private fun SoundLibraryViewModel.editorActions(id: ClickSoundsId.Database): SoundEditorActions {
    val viewModel = this
    return object : SoundEditorActions {
        override fun onPreviewToggle() = viewModel.onItemPreviewToggle(id)

        override fun onNameChange(name: String) = viewModel.onNameChange(id, name)

        override fun onFileSelect(type: ClickSoundType) = viewModel.onItemSoundSelect(id, type)

        override fun onSameSoundForWeakBeatChange(isSame: Boolean) = viewModel.onSameSoundForWeakBeatChange(id, isSame)

        override fun onVolumeChange(type: ClickSoundType, volume: Float) = viewModel.onVolumeChange(id, type, volume)

        override fun onPitchChange(type: ClickSoundType, pitch: Int) = viewModel.onPitchChange(id, type, pitch)

        override fun onRemove() = viewModel.onItemRemove(id)

        override fun onDone() = viewModel.onEditorDismiss()
    }
}

private val PreviewPeaksStrong = listOf(
    0.95f, 0.9f, 0.8f, 0.7f, 0.62f, 0.5f, 0.44f, 0.36f, 0.3f, 0.26f, 0.2f, 0.17f, 0.14f, 0.11f, 0.09f, 0.07f, 0.06f, 0.05f, 0.04f, 0.03f,
)

private val PreviewPeaksWeak = listOf(
    0.6f, 0.65f, 0.55f, 0.5f, 0.45f, 0.42f, 0.38f, 0.35f, 0.3f, 0.28f, 0.25f, 0.22f, 0.2f, 0.18f, 0.15f, 0.12f, 0.1f, 0.08f, 0.06f, 0.05f,
)

fun previewSoundLibraryState(editorOpen: Boolean = false): SoundLibraryState {
    val studioKit = UserSoundsItem(
        id = ClickSoundsId.Database(0L),
        name = "Studio kit",
        fallbackName = "kick 01",
        strongBeat = SoundSlot("kick_01.wav", hasError = false, volume = 1f, pitch = 0, waveform = PreviewPeaksStrong),
        weakBeat = SoundSlot("hat_closed_tight_long_name.wav", hasError = false, volume = 0.7f, pitch = 2, waveform = PreviewPeaksWeak),
        isWeakBeatSameAsStrong = false,
        selected = false,
        isPlaying = true,
    )
    val rimshot = UserSoundsItem(
        id = ClickSoundsId.Database(1L),
        name = "",
        fallbackName = "rimshot dry",
        strongBeat = SoundSlot("rimshot_dry.aiff", hasError = false, volume = 1f, pitch = 0, waveform = PreviewPeaksStrong),
        weakBeat = SoundSlot("no_access.mp3", hasError = true, volume = 1f, pitch = 0, waveform = emptyList()),
        isWeakBeatSameAsStrong = false,
        selected = false,
        isPlaying = false,
    )
    return SoundLibraryState(
        builtinItems = BuiltinClickSounds.entries.map { BuiltinSoundsItem(it, selected = it == BuiltinClickSounds.BEEP) },
        userItems = listOf(studioKit, rimshot),
        previewBpm = 120.bpm,
        previewTimeSignature = TimeSignature(4, 4),
        previewProgress = PlayProgress(position = 1600.milliseconds, isPaused = true),
        editor = if (editorOpen) SoundEditorState(studioKit.id, isNew = false) else null,
    )
}

private class PreviewSoundLibraryViewModel(state: SoundLibraryState) : SoundLibraryViewModel {
    override val state: StateFlow<SoundLibraryState?> = MutableStateFlow(state)

    override fun onBackClick() = Unit

    override fun onAddNewClick() = Unit

    override fun onItemClick(id: ClickSoundsId) = Unit

    override fun onItemPreviewToggle(id: ClickSoundsId) = Unit

    override fun onItemEdit(id: ClickSoundsId.Database) = Unit

    override fun onItemRemove(id: ClickSoundsId.Database) = Unit

    override fun onUndoRemove() = Unit

    override fun onRemovedMessageDismiss() = Unit

    override fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType) = Unit

    override fun onEditorDismiss() = Unit

    override fun onNameChange(id: ClickSoundsId.Database, name: String) = Unit

    override fun onSameSoundForWeakBeatChange(id: ClickSoundsId.Database, isSame: Boolean) = Unit

    override fun onVolumeChange(id: ClickSoundsId.Database, type: ClickSoundType, volume: Float) = Unit

    override fun onPitchChange(id: ClickSoundsId.Database, type: ClickSoundType, pitch: Int) = Unit
}

@Preview
@Composable
fun SoundLibraryScreenPreview() = ClickTrackTheme {
    SoundLibraryScreenView(viewModel = PreviewSoundLibraryViewModel(previewSoundLibraryState()))
}

@Preview
@Composable
fun SoundLibraryEmptyScreenPreview() = ClickTrackTheme {
    SoundLibraryScreenView(viewModel = PreviewSoundLibraryViewModel(previewSoundLibraryState().copy(userItems = emptyList())))
}

@Preview
@Composable
fun SoundEditorPreview() = ClickTrackTheme {
    val state = previewSoundLibraryState(editorOpen = true)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxSize()) {
        SoundEditorView(
            item = state.editedItem!!,
            isNew = false,
            actions = PreviewSoundLibraryViewModel(state).editorActions(state.editedItem!!.id),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Preview
@Composable
fun NewSoundEditorPreview() = ClickTrackTheme {
    val item = previewSoundLibraryState().userItems.first().copy(
        name = "",
        weakBeat = SoundSlot(null, hasError = false, volume = 1f, pitch = 0, waveform = emptyList()),
        isPlaying = false,
    )
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxSize()) {
        SoundEditorView(
            item = item,
            isNew = true,
            actions = PreviewSoundLibraryViewModel(previewSoundLibraryState()).editorActions(item.id),
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
