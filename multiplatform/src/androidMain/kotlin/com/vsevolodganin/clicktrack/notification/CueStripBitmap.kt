package com.vsevolodganin.clicktrack.notification

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.DisplayMetrics
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.asAndroidPath
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import com.vsevolodganin.clicktrack.model.ClickTrack
import com.vsevolodganin.clicktrack.ui.piece.cueStripSegments
import com.vsevolodganin.clicktrack.ui.piece.tempoFillPath
import kotlin.math.min
import kotlin.math.roundToInt

class CueStripProgress(val fraction: Float, @param:ColorInt val color: Int)

fun cueStripBitmap(
    metrics: DisplayMetrics,
    clickTrack: ClickTrack,
    @ColorInt trackColor: Int,
    heightDp: Float = STRIP_HEIGHT_DP,
    progress: CueStripProgress? = null,
    fillColor: (cueIndex: Int) -> Int,
): Bitmap? {
    val segments = clickTrack.cueStripSegments().ifEmpty { return null }
    val screenWidth = min(metrics.widthPixels, metrics.heightPixels) / metrics.density
    val width = min(screenWidth, MAX_STRIP_WIDTH_DP) * metrics.density
    val height = heightDp * metrics.density
    val gap = min(STRIP_GAP_DP * metrics.density, width / segments.size / 4)
    val bitmap = createBitmap(width.roundToInt(), height.roundToInt())
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    segments.forEachIndexed { index, segment ->
        val left = segment.start * width
        val right = segment.end * width - if (index == segments.lastIndex) 0f else gap
        if (right <= left) return@forEachIndexed

        val radius = min(STRIP_CORNER_RADIUS_DP * metrics.density, (right - left) / 3)
        val shape = Path().apply { addRoundRect(RectF(left, 0f, right, height), radius, radius, Path.Direction.CW) }
        val fill = tempoFillPath(
            left = left,
            right = right,
            startTop = height * (1f - segment.fillLevel),
            endTop = height * (1f - segment.endFillLevel),
            bottom = height,
        ).asAndroidPath()
        fill.op(shape, Path.Op.INTERSECT)

        paint.color = trackColor
        canvas.drawPath(shape, paint)
        paint.color = fillColor(index)
        canvas.drawPath(fill, paint)

        if (progress != null) {
            paint.color = progress.color
            canvas.withClip(0f, 0f, width * progress.fraction, height) { drawPath(fill, paint) }
        }
    }

    return bitmap
}

private const val STRIP_HEIGHT_DP = 32f
private const val MAX_STRIP_WIDTH_DP = 400f
private const val STRIP_GAP_DP = 2f
private const val STRIP_CORNER_RADIUS_DP = 3f
