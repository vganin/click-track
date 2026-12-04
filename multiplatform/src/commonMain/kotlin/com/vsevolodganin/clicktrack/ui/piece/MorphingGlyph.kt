package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.ui.theme.ClickTrackTheme

enum class MorphingGlyph(internal val from: List<GlyphSegment>, internal val to: List<GlyphSegment>) {
    MINUS_TO_CROSS(
        from = listOf(
            GlyphSegment(Offset(6f, 12f), Offset(18f, 12f)),
            GlyphSegment(Offset(6f, 12f), Offset(18f, 12f)),
        ),
        to = listOf(
            GlyphSegment(Offset(6.5f, 6.5f), Offset(17.5f, 17.5f)),
            GlyphSegment(Offset(6.5f, 17.5f), Offset(17.5f, 6.5f)),
        ),
    ),
    PLUS_TO_CHECK(
        from = listOf(
            GlyphSegment(Offset(6f, 12f), Offset(18f, 12f)),
            GlyphSegment(Offset(12f, 18f), Offset(12f, 6f)),
        ),
        to = listOf(
            GlyphSegment(Offset(4.5f, 12.5f), Offset(9f, 17f)),
            GlyphSegment(Offset(9f, 17f), Offset(19.5f, 6.5f)),
        ),
    ),
}

internal class GlyphSegment(val start: Offset, val end: Offset)

@Composable
fun MorphingGlyphIcon(glyph: MorphingGlyph, progress: Float, contentDescription: String?, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(
        modifier = modifier
            .size(24.dp)
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
    ) {
        val scale = size.width / GLYPH_GRID_SIZE
        for ((from, to) in glyph.from.zip(glyph.to)) {
            drawLine(
                color = color,
                start = lerp(from.start, to.start, progress) * scale,
                end = lerp(from.end, to.end, progress) * scale,
                strokeWidth = GLYPH_STROKE_WIDTH * scale,
                cap = StrokeCap.Square,
            )
        }
    }
}

private const val GLYPH_GRID_SIZE = 24f
private const val GLYPH_STROKE_WIDTH = 2f

@Preview
@Composable
private fun Preview() = ClickTrackTheme {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
        for (glyph in MorphingGlyph.entries) {
            for (progress in listOf(0f, 0.5f, 1f)) {
                MorphingGlyphIcon(glyph = glyph, progress = progress, contentDescription = null)
            }
        }
    }
}
