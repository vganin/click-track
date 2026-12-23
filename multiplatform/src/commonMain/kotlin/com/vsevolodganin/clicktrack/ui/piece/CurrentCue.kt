package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.cue_default_name
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.model.PlayProgress
import com.vsevolodganin.clicktrack.model.cueAt
import org.jetbrains.compose.resources.stringResource

@Composable
fun rememberCurrentCueIndex(clickTrack: ClickTrack, progress: PlayProgress?): Int {
    fun currentIndex() = progress?.let { clickTrack.cueAt(it.realPosition)?.index } ?: 0
    var index by remember(clickTrack, progress) { mutableStateOf(currentIndex()) }

    LaunchedEffect(clickTrack, progress) {
        if (progress == null || progress.isPaused) return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            index = currentIndex()
        }
    }

    return index
}

@Composable
fun ClickTrack.cueDisplayName(index: Int): String = cueDisplayName(cues[index].name, index)

@Composable
fun cueDisplayName(name: String?, index: Int): String {
    return name?.takeIf(String::isNotBlank) ?: stringResource(Res.string.cue_default_name, index + 1)
}
