package com.vsevolodganin.clicktrack.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.bpm
import com.vsevolodganin.clicktrack.ui.piece.cueStripSegments
import com.vsevolodganin.clicktrack.ui.preview.PREVIEW_GRADUAL_TEMPO_CLICK_TRACK
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme

@Preview
@Composable
fun TempoArtworkPreview() = ClickTrackTheme {
    val artwork = TempoArtwork(
        bpm = 80.bpm,
        caption = "→ 140 BPM, 4/4",
        strip = TempoArtwork.Strip(PREVIEW_GRADUAL_TEMPO_CLICK_TRACK.value.cueStripSegments(), cueIndex = 1),
    )
    Image(
        bitmap = artwork.toBitmap(side = 512).asImageBitmap(),
        contentDescription = null,
        modifier = Modifier.padding(16.dp).size(256.dp),
    )
}
