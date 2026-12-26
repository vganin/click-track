package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.import_added
import clicktrack.multiplatform.generated.resources.import_added_count
import clicktrack.multiplatform.generated.resources.import_already_added
import clicktrack.multiplatform.generated.resources.import_already_added_count
import clicktrack.multiplatform.generated.resources.import_invalid_file
import clicktrack.multiplatform.generated.resources.import_newer_version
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

private suspend fun ImportMessage.text(): String = when (this) {
    is ImportMessage.Added -> names.singleOrNull()?.let { getString(Res.string.import_added, it) }
        ?: getPluralString(Res.plurals.import_added_count, names.size, names.size)
    is ImportMessage.AlreadyAdded -> names.singleOrNull()?.let { getString(Res.string.import_already_added, it) }
        ?: getPluralString(Res.plurals.import_already_added_count, names.size, names.size)
    ImportMessage.InvalidFile -> getString(Res.string.import_invalid_file)
    ImportMessage.FileFromNewerVersion -> getString(Res.string.import_newer_version)
}
