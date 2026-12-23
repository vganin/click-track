package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.exports_empty
import clicktrack.multiplatform.generated.resources.exports_empty_text
import clicktrack.multiplatform.generated.resources.exports_not_opened
import clicktrack.multiplatform.generated.resources.exports_not_opened_text
import clicktrack.multiplatform.generated.resources.play_click_track_export_to_audio_file
import com.vsevolodganin.clicktrack.drawer.DrawerMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString

@Composable
fun DrawerMessages(messages: Flow<DrawerMessage>) {
    val hostState = remember { SnackbarHostState() }

    LaunchedEffect(messages) {
        messages.collectLatest { hostState.showSnackbar(it.toVisuals()) }
    }

    SnackbarHost(hostState) { data ->
        val visuals = data.visuals as TitledVisuals
        Snackbar(modifier = Modifier.padding(12.dp)) {
            Column {
                Text(text = visuals.title, fontWeight = FontWeight.SemiBold)
                Text(text = visuals.message)
            }
        }
    }
}

private class TitledVisuals(val title: String, override val message: String) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration: SnackbarDuration = SnackbarDuration.Long
}

private suspend fun DrawerMessage.toVisuals(): TitledVisuals = when (this) {
    DrawerMessage.NoExports -> TitledVisuals(
        title = getString(Res.string.exports_empty),
        message = getString(Res.string.exports_empty_text, getString(Res.string.play_click_track_export_to_audio_file)),
    )
    is DrawerMessage.ExportsNotOpened -> TitledVisuals(
        title = getString(Res.string.exports_not_opened),
        message = getString(Res.string.exports_not_opened_text, path),
    )
}
