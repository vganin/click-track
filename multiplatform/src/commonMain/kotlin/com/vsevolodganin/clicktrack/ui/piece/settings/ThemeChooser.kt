package com.vsevolodganin.clicktrack.ui.piece.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme

data class ThemeChooserItem(val theme: Theme, val label: String)

@Composable
fun ThemeChooser(items: List<ThemeChooserItem>, selected: Theme, onChoose: (Theme) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.forEach { item ->
            ThemeTile(
                item = item,
                isSelected = item.theme == selected,
                onClick = { onChoose(item.theme) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeTile(item: ThemeChooserItem, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .border(
                    width = 2.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(4.dp)
                .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant, shape = RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawThemePreview(item.theme)
            }
            if (item.theme == Theme.AUTO) {
                Surface(
                    shape = CircleShape,
                    color = PreviewLight,
                    contentColor = PreviewDark,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 4.dp)
                        .size(18.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BatterySaver,
                        contentDescription = null,
                        modifier = Modifier.padding(3.dp),
                    )
                }
            }
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

private fun DrawScope.drawThemePreview(theme: Theme) {
    val (left, right) = when (theme) {
        Theme.LIGHT -> PreviewLight to PreviewLight
        Theme.DARK -> PreviewDark to PreviewDark
        Theme.SYSTEM, Theme.AUTO -> PreviewLight to PreviewDark
    }
    drawRect(color = left)
    if (right != left) {
        drawRect(color = right, topLeft = Offset(size.width / 2, 0f), size = Size(size.width / 2, size.height))
    }

    val lineColor = when (theme) {
        Theme.LIGHT -> PreviewLightLine
        Theme.DARK -> PreviewDarkLine
        Theme.SYSTEM, Theme.AUTO -> PreviewMixedLine
    }
    val inset = size.width * 0.14f
    val lineHeight = size.height * 0.05f
    val radius = CornerRadius(lineHeight / 2)
    drawRoundRect(lineColor, Offset(inset, size.height * 0.1f), Size(size.width - inset * 2, lineHeight), radius)
    drawCircle(PreviewAccent, radius = size.width * 0.2f, center = Offset(size.width / 2, size.height / 2))
    drawRoundRect(lineColor, Offset(inset, size.height * 0.76f), Size(size.width * 0.6f, lineHeight * 0.8f), radius)
    drawRoundRect(lineColor, Offset(inset, size.height * 0.85f), Size(size.width * 0.45f, lineHeight * 0.8f), radius)
}

private val PreviewLight = Color(0xFFEFEEEE)
private val PreviewDark = Color(0xFF1B1A1A)
private val PreviewLightLine = Color(0xFFCFC8C7)
private val PreviewDarkLine = Color(0xFF4A4343)
private val PreviewMixedLine = Color(0xFF8A8080)
private val PreviewAccent = Color(0xFFA53030)

@Preview
@Composable
private fun ThemeChooserPreview() = ClickTrackTheme {
    ThemeChooser(
        items = Theme.entries.map { ThemeChooserItem(it, it.name) },
        selected = Theme.DARK,
        onChoose = {},
        modifier = Modifier.padding(16.dp),
    )
}
