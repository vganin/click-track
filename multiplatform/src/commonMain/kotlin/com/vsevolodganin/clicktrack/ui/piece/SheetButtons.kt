package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.controlContainer

@Composable
fun SheetButtonRow(content: @Composable RowScope.() -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun PrimarySheetButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = BUTTON_HEIGHT), enabled = enabled, shape = MaterialTheme.shapes.medium) {
        Text(text)
    }
}

@Composable
fun SecondarySheetButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = BUTTON_HEIGHT),
        shape = MaterialTheme.shapes.medium,
        colors = secondarySheetButtonColors(),
    ) {
        Text(text)
    }
}

@Composable
fun secondarySheetButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.controlContainer,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

private val BUTTON_HEIGHT = 48.dp
