package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Stepper(
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseDescription: String,
    increaseDescription: String,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true,
    canIncrease: Boolean = true,
    minValueWidth: Dp = 56.dp,
    valueStyle: TextStyle = MaterialTheme.typography.titleMedium,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RepeatingIconButton(onClick = onDecrease, enabled = canDecrease, size = 44.dp) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = decreaseDescription)
        }
        Text(
            text = value,
            style = valueStyle.copy(fontFeatureSettings = "tnum"),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.widthIn(min = minValueWidth),
        )
        RepeatingIconButton(onClick = onIncrease, enabled = canIncrease, size = 44.dp) {
            Icon(imageVector = Icons.Default.Add, contentDescription = increaseDescription)
        }
    }
}
