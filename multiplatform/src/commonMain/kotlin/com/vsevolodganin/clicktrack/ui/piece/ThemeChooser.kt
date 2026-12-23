package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_theme_auto
import clicktrack.multiplatform.generated.resources.settings_theme_dark
import clicktrack.multiplatform.generated.resources.settings_theme_light
import clicktrack.multiplatform.generated.resources.settings_theme_system
import com.vsevolodganin.clicktrack.theme.Theme
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme
import com.vsevolodganin.clicktrack.ui.theme.DarkScheme
import com.vsevolodganin.clicktrack.ui.theme.LightScheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun ThemeChooser(selected: Theme, onSelect: (Theme) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (theme in listOf(Theme.SYSTEM, Theme.LIGHT, Theme.DARK, Theme.AUTO)) {
            ThemeTile(
                theme = theme,
                isSelected = theme == selected,
                onClick = { onSelect(theme) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeTile(theme: Theme, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .border(width = 3.dp, color = if (isSelected) colors.primary else colors.background, shape = RoundedCornerShape(16.dp))
                .padding(5.dp)
                .clip(RoundedCornerShape(11.dp))
                .border(width = 1.dp, color = colors.outline, shape = RoundedCornerShape(11.dp)),
        ) {
            ThemePicture(if (theme == Theme.DARK) DarkScheme else LightScheme)
            if (theme == Theme.SYSTEM || theme == Theme.AUTO) {
                ThemePicture(DarkScheme, modifier = Modifier.clip(RightHalfShape))
            }
        }
        Text(
            text = stringResource(
                when (theme) {
                    Theme.LIGHT -> Res.string.settings_theme_light
                    Theme.DARK -> Res.string.settings_theme_dark
                    Theme.SYSTEM -> Res.string.settings_theme_system
                    Theme.AUTO -> Res.string.settings_theme_auto
                },
            ),
            modifier = Modifier.padding(vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ThemePicture(scheme: ColorScheme, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        for ((height, color) in listOf(1f to scheme.primary, 0.5f to scheme.outline, 0.5f to scheme.outline)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(height)
                    .background(color = color, shape = RoundedCornerShape(4.dp)),
            )
        }
    }
}

private val RightHalfShape = GenericShape { size, _ ->
    moveTo(size.width * 0.58f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height)
    lineTo(size.width * 0.42f, size.height)
    close()
}

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    ThemeChooser(selected = Theme.SYSTEM, onSelect = {})
}
