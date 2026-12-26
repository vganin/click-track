package com.vsevolodganin.clicktrack.wear.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.ClickTrackWithDatabaseId
import com.vsevolodganin.clicktrack.wear.R

@Composable
fun ClickTracksScreen(
    clickTracks: List<ClickTrackWithDatabaseId>,
    onClick: (ClickTrackId.Database) -> Unit,
    onNewClick: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    ScreenScaffold(listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            item {
                ListHeader { Text(stringResource(R.string.wear_click_tracks)) }
            }
            if (clickTracks.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.wear_click_tracks_empty),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            items(clickTracks, key = { it.id.value }) { (id, clickTrack) ->
                FilledTonalButton(
                    onClick = { onClick(id) },
                    modifier = Modifier.fillMaxWidth(),
                    secondaryLabel = {
                        Text(pluralStringResource(R.plurals.wear_cue_count, clickTrack.cues.size, clickTrack.cues.size))
                    },
                    label = { Text(clickTrack.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                )
            }
            item {
                FilledTonalButton(
                    onClick = onNewClick,
                    modifier = Modifier.fillMaxWidth(),
                    icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                    label = { Text(stringResource(R.string.wear_new_click_track)) },
                )
            }
        }
    }
}
