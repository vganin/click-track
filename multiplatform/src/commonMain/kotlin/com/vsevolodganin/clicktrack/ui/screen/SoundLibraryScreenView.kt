package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.click_track_removed
import clicktrack.multiplatform.generated.resources.delete_confirmation
import clicktrack.multiplatform.generated.resources.delete_sounds_confirmation
import clicktrack.multiplatform.generated.resources.general_undo
import clicktrack.multiplatform.generated.resources.sound_library_add
import clicktrack.multiplatform.generated.resources.sound_library_choose_file
import clicktrack.multiplatform.generated.resources.sound_library_file_error
import clicktrack.multiplatform.generated.resources.sound_library_listen
import clicktrack.multiplatform.generated.resources.sound_library_screen_title
import clicktrack.multiplatform.generated.resources.sound_library_stop
import clicktrack.multiplatform.generated.resources.sound_library_strong_beat
import clicktrack.multiplatform.generated.resources.sound_library_unknown_file
import clicktrack.multiplatform.generated.resources.sound_library_weak_beat
import clicktrack.multiplatform.generated.resources.sounds_removed
import com.vsevolodganin.clicktrack.model.BeatAccent
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds
import com.vsevolodganin.clicktrack.model.ClickSoundType
import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.soundlibrary.SelectableClickSoundsItem
import com.vsevolodganin.clicktrack.soundlibrary.SoundFile
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryState
import com.vsevolodganin.clicktrack.soundlibrary.SoundLibraryViewModel
import com.vsevolodganin.clicktrack.ui.piece.BeatAccentIcon
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.PlayStopIcon
import com.vsevolodganin.clicktrack.ui.piece.SelectableCard
import com.vsevolodganin.clicktrack.ui.piece.SelectionMark
import com.vsevolodganin.clicktrack.ui.piece.SelectionTopBar
import com.vsevolodganin.clicktrack.ui.piece.soundsName
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer
import com.vsevolodganin.clicktrack.utils.compose.SwipeToDelete
import com.vsevolodganin.clicktrack.utils.compose.copy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SoundLibraryScreenView(viewModel: SoundLibraryViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()
    val selectionIds by viewModel.selectionIds.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    RemovedMessage(viewModel, snackbarHostState)

    Scaffold(
        topBar = {
            if (selectionIds.isEmpty()) {
                DarkTopAppBarWithBack(
                    onBackClick = viewModel::onBackClick,
                    title = { Text(stringResource(Res.string.sound_library_screen_title)) },
                )
            } else {
                SelectionTopBar(
                    count = selectionIds.size,
                    isEverythingSelected = selectionIds.size == state?.items.orEmpty().count {
                        it is SelectableClickSoundsItem.UserDefined
                    },
                    onClose = viewModel::onSelectionClose,
                    onToggleAll = viewModel::onSelectionToggleAll,
                    deleteConfirmation = selectionIds.singleOrNull()?.let { stringResource(Res.string.delete_confirmation, soundsName(it)) }
                        ?: pluralStringResource(Res.plurals.delete_sounds_confirmation, selectionIds.size, selectionIds.size),
                    onDelete = viewModel::onSelectionRemove,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { paddingValues ->
        Content(
            viewModel = viewModel,
            state = state ?: return@Scaffold,
            selectionIds = selectionIds,
            paddingValues = paddingValues,
        )
    }
}

@Composable
private fun RemovedMessage(viewModel: SoundLibraryViewModel, snackbarHostState: SnackbarHostState) {
    val removedIds = viewModel.removedIds.collectAsState().value.ifEmpty { return }
    val message = removedIds.singleOrNull()?.let { stringResource(Res.string.click_track_removed, soundsName(it)) }
        ?: pluralStringResource(Res.plurals.sounds_removed, removedIds.size, removedIds.size)
    val undo = stringResource(Res.string.general_undo)

    LaunchedEffect(removedIds, message, undo) {
        val result = snackbarHostState.showSnackbar(message = message, actionLabel = undo, duration = SnackbarDuration.Long)
        when (result) {
            SnackbarResult.ActionPerformed -> viewModel.onUndoRemove()
            SnackbarResult.Dismissed -> viewModel.onRemovedMessageDismiss()
        }
    }
}

@Composable
private fun Content(
    viewModel: SoundLibraryViewModel,
    state: SoundLibraryState,
    selectionIds: Set<ClickSoundsId.Database>,
    paddingValues: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = paddingValues.copy(
            top = paddingValues.calculateTopPadding() + 8.dp,
            bottom = paddingValues.calculateBottomPadding() + 24.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(items = state.items, key = { Json.encodeToString(it.id) }) { item ->
            when (item) {
                is SelectableClickSoundsItem.Builtin -> BuiltinSoundsCard(
                    viewModel = viewModel,
                    item = item,
                    isSelecting = selectionIds.isNotEmpty(),
                    modifier = Modifier.animateItem(),
                )
                is SelectableClickSoundsItem.UserDefined -> UserSoundsCard(
                    viewModel = viewModel,
                    item = item,
                    isSelecting = selectionIds.isNotEmpty(),
                    isSelected = item.id in selectionIds,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        item(key = "add") {
            Button(
                onClick = viewModel::onAddNewClick,
                modifier = Modifier
                    .animateItem()
                    .widthIn(max = MAX_CONTENT_WIDTH)
                    .padding(start = 12.dp, top = 8.dp, end = 12.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.controlContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Text(
                    text = stringResource(Res.string.sound_library_add),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun BuiltinSoundsCard(
    viewModel: SoundLibraryViewModel,
    item: SelectableClickSoundsItem.Builtin,
    isSelecting: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(max = MAX_CONTENT_WIDTH)
            .padding(horizontal = 12.dp, vertical = CARD_VERTICAL_PADDING)
            .fillMaxWidth()
            .alpha(if (isSelecting) 0.38f else 1f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        SoundsHeader(
            viewModel = viewModel,
            item = item,
            canPlay = true,
            isSelecting = isSelecting,
            modifier = Modifier.selectable(
                selected = item.selected,
                enabled = !isSelecting,
                role = Role.RadioButton,
                onClick = { viewModel.onItemClick(item.id) },
            ),
        )
    }
}

@Composable
private fun UserSoundsCard(
    viewModel: SoundLibraryViewModel,
    item: SelectableClickSoundsItem.UserDefined,
    isSelecting: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    SwipeToDelete(
        onDeleted = { viewModel.onItemRemove(item.id) },
        modifier = modifier
            .widthIn(max = MAX_CONTENT_WIDTH)
            .padding(horizontal = 12.dp),
        contentPadding = CARD_VERTICAL_PADDING,
        isEnabled = !isSelecting,
    ) {
        SelectableCard(
            isSelecting = isSelecting,
            isSelected = isSelected,
            onClick = { viewModel.onItemClick(item.id) },
            onToggleSelection = { viewModel.onItemSelectionToggle(item.id) },
            modifier = Modifier.padding(vertical = CARD_VERTICAL_PADDING),
        ) {
            SoundsHeader(
                viewModel = viewModel,
                item = item,
                canPlay = item.canPlay,
                isSelecting = isSelecting,
                isMarked = isSelected,
                modifier = if (isSelecting) {
                    Modifier
                } else {
                    Modifier.semantics {
                        role = Role.RadioButton
                        selected = item.selected
                    }
                },
            )
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FileSlot(
                    label = stringResource(Res.string.sound_library_strong_beat),
                    accent = BeatAccent.STRONG,
                    file = item.strongBeat,
                    onClick = { viewModel.onItemSoundSelect(item.id, ClickSoundType.STRONG) },
                    isEnabled = !isSelecting,
                    modifier = Modifier.weight(1f),
                )
                FileSlot(
                    label = stringResource(Res.string.sound_library_weak_beat),
                    accent = BeatAccent.WEAK,
                    file = item.weakBeat,
                    onClick = { viewModel.onItemSoundSelect(item.id, ClickSoundType.WEAK) },
                    isEnabled = !isSelecting,
                    modifier = Modifier.weight(1f),
                )
            }
            if (item.hasError) {
                FileError(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp))
            }
        }
    }
}

@Composable
private fun SoundsHeader(
    viewModel: SoundLibraryViewModel,
    item: SelectableClickSoundsItem,
    canPlay: Boolean,
    isSelecting: Boolean,
    modifier: Modifier = Modifier,
    isMarked: Boolean? = null,
) {
    val name = soundsName(item.id)

    Row(
        modifier = modifier
            .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = item.selected, onClick = null)
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        when {
            !isSelecting -> ListenButton(
                name = name,
                isPlaying = item.isPlaying,
                isEnabled = canPlay || item.isPlaying,
                onClick = { viewModel.onItemSoundTestToggle(item.id) },
            )
            isMarked != null -> SelectionMark(isSelected = isMarked, modifier = Modifier.size(48.dp))
            else -> Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun ListenButton(name: String, isPlaying: Boolean, isEnabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(if (isPlaying) Res.string.sound_library_stop else Res.string.sound_library_listen, name)

    FilledIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = description },
        enabled = isEnabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (isPlaying) colors.primary else colors.controlContainer,
            contentColor = if (isPlaying) colors.onPrimary else colors.onSurface,
        ),
    ) {
        PlayStopIcon(isPlaying)
    }
}

@Composable
private fun FileSlot(
    label: String,
    accent: BeatAccent,
    file: SoundFile?,
    onClick: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val hasError = file?.hasError == true

    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = isEnabled,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.controlContainer,
        border = if (hasError) BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.error) else null,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BeatAccentIcon(accent = if (hasError) BeatAccent.MUTED else accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = when {
                        file == null -> stringResource(Res.string.sound_library_choose_file)
                        else -> file.name ?: stringResource(Res.string.sound_library_unknown_file)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis,
                )
            }
        }
    }
}

@Composable
private fun FileError(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Text(text = stringResource(Res.string.sound_library_file_error), style = MaterialTheme.typography.bodyMedium)
    }
}

private val MAX_CONTENT_WIDTH = 640.dp
private val CARD_VERTICAL_PADDING = 4.dp

@Preview
@Composable
fun SelectingSoundLibraryScreenPreview() = SoundLibraryScreenPreview(isSelecting = true)

@Preview
@Composable
fun SoundLibraryScreenPreview(isSelecting: Boolean = false) = ClickTrackTheme {
    SoundLibraryScreenView(
        viewModel = object : SoundLibraryViewModel {
            override val state: StateFlow<SoundLibraryState?> = MutableStateFlow(
                SoundLibraryState(
                    items = BuiltinClickSounds.entries.map {
                        SelectableClickSoundsItem.Builtin(
                            data = it,
                            isPlaying = false,
                            selected = it == BuiltinClickSounds.BEEP,
                        )
                    } + listOf(
                        SelectableClickSoundsItem.UserDefined(
                            id = ClickSoundsId.Database(1L),
                            strongBeat = SoundFile("rim_loud.wav", hasError = false),
                            weakBeat = SoundFile("rim_soft_second_take.wav", hasError = false),
                            isPlaying = true,
                            selected = false,
                        ),
                        SelectableClickSoundsItem.UserDefined(
                            id = ClickSoundsId.Database(2L),
                            strongBeat = SoundFile("hat_closed.wav", hasError = false),
                            weakBeat = SoundFile("hat_open.wav", hasError = true),
                            isPlaying = false,
                            selected = false,
                        ),
                    ),
                ),
            )

            override val selectionIds: StateFlow<Set<ClickSoundsId.Database>> = MutableStateFlow(
                if (isSelecting) setOf(ClickSoundsId.Database(1L)) else emptySet(),
            )

            override val removedIds: StateFlow<List<ClickSoundsId.Database>> = MutableStateFlow(emptyList())

            override fun onBackClick() = Unit

            override fun onAddNewClick() = Unit

            override fun onItemClick(id: ClickSoundsId) = Unit

            override fun onItemRemove(id: ClickSoundsId.Database) = Unit

            override fun onItemSelectionToggle(id: ClickSoundsId.Database) = Unit

            override fun onSelectionToggleAll() = Unit

            override fun onSelectionClose() = Unit

            override fun onSelectionRemove() = Unit

            override fun onUndoRemove() = Unit

            override fun onRemovedMessageDismiss() = Unit

            override fun onItemSoundSelect(id: ClickSoundsId.Database, type: ClickSoundType) = Unit

            override fun onItemSoundTestToggle(id: ClickSoundsId) = Unit
        },
    )
}
