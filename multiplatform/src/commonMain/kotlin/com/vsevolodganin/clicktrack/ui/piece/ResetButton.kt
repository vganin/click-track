package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalFocusManager

@Composable
fun ResetButton(onClick: () -> Unit, enabled: Boolean, description: String) {
    val focusManager = LocalFocusManager.current

    IconButton(
        onClick = {
            focusManager.clearFocus()
            onClick()
        },
        enabled = enabled,
    ) {
        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = description)
    }
}
