package com.vsevolodganin.clicktrack.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.multiplatform.R
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_CLICK_TRACK_1
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme

@Preview
@Composable
fun PlayingNowNotificationPreview() = PlayingNowNotificationPreview(next = "Then Cue 2, 120 BPM, 5/4")

@Preview
@Composable
fun VampPlayingNowNotificationPreview() = PlayingNowNotificationPreview(next = "Repeats, then Cue 2, 120 BPM, 5/4")

@Composable
private fun PlayingNowNotificationPreview(next: String) = ClickTrackTheme {
    val content = PlayingNowNotificationContent(
        title = PREVIEW_CLICK_TRACK_1.value.name,
        text = "Cue 1, 60 BPM, 3/4",
        status = null,
        next = next,
        track = PlayingNowNotificationContent.Track(PREVIEW_CLICK_TRACK_1.value, cueIndex = 0),
        buttons = emptyList(),
        artwork = PlayerArtwork(
            tempo = TempoArtwork(60.bpm, caption = "BPM, 3/4", strip = null),
            shape = TempoArtwork.Strip(emptyList(), cueIndex = 0),
        ),
    )

    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        listOf(false, true).forEach { isExpanded ->
            AndroidView(
                factory = { context -> playingNowNotificationView(context, content, isExpanded).apply(context, null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = colorResource(R.color.blood_red), shape = RoundedCornerShape(24.dp))
                    .padding(16.dp),
            )
        }
    }
}
