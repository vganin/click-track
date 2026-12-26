package com.vsevolodganin.clicktrack.player

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaArtwork(val bitmap: Bitmap, val data: ByteArray)

@OptIn(UnstableApi::class)
class MediaArtworkLoader : BitmapLoader {
    private var current: Pair<PlayerArtwork, MediaArtwork>? = null

    suspend fun load(artwork: PlayerArtwork): MediaArtwork {
        current?.let { (loaded, image) -> if (loaded == artwork) return image }
        val image = withContext(Dispatchers.Default) {
            val bitmap = artwork.toBitmap(ARTWORK_SIDE)
            MediaArtwork(bitmap, bitmap.toPng())
        }
        current = artwork to image
        return image
    }

    override fun supportsMimeType(mimeType: String): Boolean = mimeType == "image/png"

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val bitmap = current?.second?.takeIf { it.data.contentEquals(data) }?.bitmap
            ?: BitmapFactory.decodeByteArray(data, 0, data.size)
            ?: return Futures.immediateFailedFuture(IllegalArgumentException("Can't decode artwork"))
        return Futures.immediateFuture(bitmap)
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        return Futures.immediateFailedFuture(UnsupportedOperationException("Artwork has no URI"))
    }

    private companion object {
        const val ARTWORK_SIDE = 512
    }
}

fun PlayerArtwork.toBitmap(side: Int): Bitmap {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) shape.toBackdrop(side) else tempo.toBitmap(side)
}

private fun TempoArtwork.Strip.toBackdrop(side: Int): Bitmap {
    val bitmap = createBitmap(side, side)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val gap = side * BACKDROP_GAP
    val radius = side * BACKDROP_CORNER_RADIUS
    canvas.drawColor(BACKDROP_COLOR)

    segments.forEachIndexed { index, segment ->
        val left = segment.start * side
        val width = (segment.end - segment.start) * side
        val right = left + width - if (index == segments.lastIndex) 0f else min(gap, width / 4)
        if (right <= left || segment.fillLevel <= 0) return@forEachIndexed

        fun top(fillLevel: Float) = side * (BACKDROP_BOTTOM - fillLevel * BACKDROP_HEIGHT)
        val corner = min(radius, (right - left) / 3)
        paint.color = if (index == cueIndex) BACKDROP_CURRENT_COLOR else BACKDROP_OTHER_COLOR
        if (segment.fillLevel == segment.endFillLevel) {
            canvas.drawRoundRect(left, top(segment.fillLevel), right, side + corner, corner, corner, paint)
        } else {
            val shape = Path().apply {
                moveTo(left, top(segment.fillLevel))
                lineTo(right, top(segment.endFillLevel))
                lineTo(right, side.toFloat())
                lineTo(left, side.toFloat())
                close()
            }
            canvas.drawPath(shape, paint)
        }
    }
    return bitmap
}

fun TempoArtwork.toBitmap(side: Int): Bitmap {
    val bitmap = createBitmap(side, side)
    val canvas = Canvas(bitmap)
    canvas.drawColor(TempoArtworkDesign.BACKGROUND_COLOR)
    strip?.let { canvas.drawStrip(it, side.toDouble()) }
    canvas.drawTempo(this, side.toDouble())
    return bitmap
}

private fun Canvas.drawTempo(artwork: TempoArtwork, side: Double) {
    val maxWidth = (side * (1 - TempoArtworkDesign.INSET * 2)).toFloat()
    val tempo = artwork.bpm.value.toString()
    val tempoPaint = textPaint(tempo, side * TempoArtworkDesign.TEMPO_SIZE, TEMPO_WEIGHT, TempoArtworkDesign.TEMPO_COLOR, maxWidth)
    val captionPaint = textPaint(
        text = artwork.caption,
        size = side * TempoArtworkDesign.CAPTION_SIZE,
        weight = CAPTION_WEIGHT,
        color = TempoArtworkDesign.CAPTION_COLOR,
        maxWidth = maxWidth,
    )

    val center = (side / 2).toFloat()
    val textHeight = (tempoPaint.lineHeight + captionPaint.lineHeight).toDouble()
    val top = TempoArtworkDesign.textTop(artwork.strip != null, side, textHeight).toFloat()
    drawText(tempo, center, top - tempoPaint.ascent(), tempoPaint)
    drawText(artwork.caption, center, top + tempoPaint.lineHeight - captionPaint.ascent(), captionPaint)
}

private val Paint.lineHeight: Float get() = descent() - ascent()

private fun textPaint(text: String, size: Double, weight: Int, color: Int, maxWidth: Float): Paint {
    return Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size.toFloat()
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
        typeface = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.SANS_SERIF, weight, false)
        } else {
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val width = measureText(text)
        if (width > maxWidth) textSize *= maxWidth / width
    }
}

private fun Canvas.drawStrip(strip: TempoArtwork.Strip, side: Double) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    TempoArtworkDesign.stripBars(strip, side).forEach { bar ->
        val left = bar.left.toFloat()
        val right = (bar.left + bar.width).toFloat()
        val bottom = (bar.top + bar.height).toFloat()
        val radius = bar.cornerRadius.toFloat()
        val shape = Path().apply { addRoundRect(RectF(left, bar.top.toFloat(), right, bottom), radius, radius, Path.Direction.CW) }

        paint.color = TempoArtworkDesign.EMPTY_COLOR
        drawPath(shape, paint)
        paint.color = bar.fillColor
        withClip(left, bottom - bar.fillHeight.toFloat(), right, bottom) { drawPath(shape, paint) }
    }
}

private fun Bitmap.toPng(): ByteArray = ByteArrayOutputStream().use { stream ->
    compress(Bitmap.CompressFormat.PNG, 100, stream)
    stream.toByteArray()
}

private const val BACKDROP_COLOR = 0xFFA53030.toInt()
private const val BACKDROP_CURRENT_COLOR = 0xFFFF6257.toInt()
private const val BACKDROP_OTHER_COLOR = 0xFFD0504A.toInt()
private const val BACKDROP_BOTTOM = 0.76f
private const val BACKDROP_HEIGHT = 0.46f
private const val BACKDROP_GAP = 0.008f
private const val BACKDROP_CORNER_RADIUS = 0.018f
private const val TEMPO_WEIGHT = 600
private const val CAPTION_WEIGHT = 500
