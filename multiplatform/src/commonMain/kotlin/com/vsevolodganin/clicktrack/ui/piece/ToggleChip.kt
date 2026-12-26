package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.controlContainer

@Composable
fun ToggleChip(text: String, icon: ImageVector, isOn: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Surface(
        checked = isOn,
        onCheckedChange = { onToggle() },
        modifier = modifier,
        shape = CircleShape,
        color = if (isOn) colors.inverseSurface else colors.controlContainer,
        contentColor = if (isOn) colors.inverseOnSurface else colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .height(44.dp)
                .padding(start = 12.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}
