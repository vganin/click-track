package com.vsevolodganin.clicktrack.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.opened_file_description
import clicktrack.multiplatform.generated.resources.opened_file_save
import clicktrack.multiplatform.generated.resources.opened_file_save_count
import clicktrack.multiplatform.generated.resources.opened_file_title
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.openedfile.OpenedFileState
import com.vsevolodganin.clicktrack.openedfile.OpenedFileViewModel
import com.vsevolodganin.clicktrack.ui.piece.ClickTrackPlayButton
import com.vsevolodganin.clicktrack.ui.piece.CueStrip
import com.vsevolodganin.clicktrack.ui.piece.DarkTopAppBarWithBack
import com.vsevolodganin.clicktrack.ui.piece.description
import com.vsevolodganin.clicktrack.ui.piece.keepBelowAppMessages
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_2
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun OpenedFileScreenView(viewModel: OpenedFileViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            DarkTopAppBarWithBack(
                onBackClick = viewModel::onBackClick,
                title = { Text(text = stringResource(Res.string.opened_file_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        },
        bottomBar = {
            if (state.items.isNotEmpty()) SaveBar(count = state.items.size, onSaveClick = viewModel::onSaveClick)
        },
        modifier = modifier,
    ) { paddingValues ->
        Content(state = state, onItemTogglePlay = viewModel::onItemTogglePlay, paddingValues = paddingValues)
    }
}

@Composable
private fun Content(state: OpenedFileState, onItemTogglePlay: (ClickTrackId.Opened) -> Unit, paddingValues: PaddingValues) {
    LazyColumn(
        modifier = Modifier.padding(paddingValues).fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Text(
                text = stringResource(Res.string.opened_file_description),
                modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(items = state.items, key = { it.id.value }) { item ->
            OpenedClickTrackCard(item = item, onTogglePlay = { onItemTogglePlay(item.id) })
        }
    }
}

@Composable
private fun OpenedClickTrackCard(item: OpenedFileState.Item, onTogglePlay: () -> Unit) {
    Card(modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.clickTrack.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.clickTrack.description(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ClickTrackPlayButton(isPlaying = item.progress?.isPaused == false, onClick = onTogglePlay)
        }
        CueStrip(
            clickTrack = item.clickTrack,
            progress = item.progress,
            modifier = Modifier.padding(14.dp).fillMaxWidth().height(44.dp),
        )
    }
}

@Composable
private fun SaveBar(count: Int, onSaveClick: () -> Unit) {
    Box(
        modifier = Modifier.keepBelowAppMessages().fillMaxWidth().navigationBarsPadding().padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Button(onClick = onSaveClick, modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth().heightIn(min = 56.dp)) {
            Text(
                text = if (count == 1) {
                    stringResource(Res.string.opened_file_save)
                } else {
                    pluralStringResource(Res.plurals.opened_file_save_count, count, count)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

private val MAX_CONTENT_WIDTH = 640.dp

@Preview
@Composable
fun OpenedFileScreenPreview() = ClickTrackTheme {
    OpenedFileScreenView(
        viewModel = object : OpenedFileViewModel {
            override val state: StateFlow<OpenedFileState> = MutableStateFlow(
                OpenedFileState(
                    listOf(
                        OpenedFileState.Item(
                            id = ClickTrackId.Opened(0),
                            clickTrack = PREVIEW_CLICK_TRACK_1.value,
                            progress = PlayProgress(position = 3.seconds, isPaused = true),
                        ),
                        OpenedFileState.Item(id = ClickTrackId.Opened(1), clickTrack = PREVIEW_CLICK_TRACK_2.value, progress = null),
                    ),
                ),
            )

            override fun onBackClick() = Unit

            override fun onItemTogglePlay(id: ClickTrackId.Opened) = Unit

            override fun onSaveClick() = Unit
        },
    )
}
