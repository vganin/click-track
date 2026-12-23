package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BeatAccent

@Composable
fun BeatAccentIcon(accent: BeatAccent, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.size(width = 20.dp, height = 36.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Segment(
            isFilled = accent == BeatAccent.STRONG,
            shape = RoundedCornerShape(
                topStart = OUTER_RADIUS,
                topEnd = OUTER_RADIUS,
                bottomEnd = INNER_RADIUS,
                bottomStart = INNER_RADIUS,
            ),
            modifier = Modifier.weight(1f),
        )
        Segment(
            isFilled = accent != BeatAccent.MUTED,
            shape = RoundedCornerShape(
                topStart = INNER_RADIUS,
                topEnd = INNER_RADIUS,
                bottomEnd = OUTER_RADIUS,
                bottomStart = OUTER_RADIUS,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Segment(isFilled: Boolean, shape: Shape, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isFilled) {
                    Modifier.background(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), shape = shape)
                } else {
                    Modifier.border(width = 1.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), shape = shape)
                },
            ),
    )
}

private val OUTER_RADIUS = 5.dp
private val INNER_RADIUS = 2.dp
