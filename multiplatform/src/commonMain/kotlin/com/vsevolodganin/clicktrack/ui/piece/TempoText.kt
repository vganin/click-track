package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import com.vsevolodganin.clicktrack.model.TEMPO_ARROW

@Composable
fun TempoText(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Text(
        text = buildAnnotatedString {
            text.split(TEMPO_ARROW).forEachIndexed { index, part ->
                if (index > 0) appendInlineContent(id = TEMPO_ARROW, alternateText = TEMPO_ARROW)
                append(part)
            }
        },
        modifier = modifier,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        inlineContent = mapOf(
            TEMPO_ARROW to InlineTextContent(Placeholder(width = 1.em, height = 1.em, PlaceholderVerticalAlign.TextCenter)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    tint = color.takeOrElse { LocalContentColor.current },
                )
            },
        ),
        style = style,
    )
}
