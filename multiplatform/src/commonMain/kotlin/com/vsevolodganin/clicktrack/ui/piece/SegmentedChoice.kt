package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.controlContainer

@Composable
fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    EqualWidthRowOrColumn(
        spacing = 4.dp,
        modifier = modifier
            .background(color = colors.controlContainer, shape = MaterialTheme.shapes.large)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        for (option in options) {
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(if (isSelected) colors.inverseSurface else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(option) }
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.inverseOnSurface else colors.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EqualWidthRowOrColumn(spacing: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val gaps = gap * (measurables.size - 1).coerceAtLeast(0)
        val widest = measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0
        val neededWidth = widest * measurables.size + gaps
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else neededWidth
        val isRow = neededWidth <= width
        val itemWidth = if (isRow) (width - gaps) / measurables.size.coerceAtLeast(1) else width
        val placeables = measurables.map { it.measure(Constraints.fixedWidth(itemWidth)) }
        val height = if (isRow) placeables.maxOfOrNull { it.height } ?: 0 else placeables.sumOf { it.height } + gaps

        layout(width, height) {
            var offset = 0
            placeables.forEach { placeable ->
                if (isRow) {
                    placeable.placeRelative(offset, (height - placeable.height) / 2)
                    offset += itemWidth + gap
                } else {
                    placeable.placeRelative(0, offset)
                    offset += placeable.height + gap
                }
            }
        }
    }
}

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    SegmentedChoice(
        options = listOf("Bars", "Beats", "Time"),
        selected = "Bars",
        onSelect = {},
        label = { it },
    )
}
