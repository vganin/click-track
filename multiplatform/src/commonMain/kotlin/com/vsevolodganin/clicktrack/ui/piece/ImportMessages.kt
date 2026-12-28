package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.import_saved
import clicktrack.multiplatform.generated.resources.import_saved_count
import com.vsevolodganin.clicktrack.share.ImportMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

@Composable
fun ImportMessages(messages: Flow<ImportMessage>) {
    val hostState = remember { SnackbarHostState() }

    LaunchedEffect(messages) {
        messages.collectLatest { hostState.showSnackbar(message = it.text(), duration = SnackbarDuration.Long) }
    }

    SnackbarHost(hostState)
}

private suspend fun ImportMessage.text(): String {
    return savedNames.singleOrNull()?.let { getString(Res.string.import_saved, it) }
        ?: getPluralString(Res.plurals.import_saved_count, savedNames.size, savedNames.size)
}
