package com.vsevolodganin.clicktrack.player

import kotlin.math.min
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGContextRestoreGState
import platform.CoreGraphics.CGContextSaveGState
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSize
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSAttributedString
import platform.Foundation.create
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIFont
import platform.UIKit.UIFontWeight
import platform.UIKit.UIFontWeightMedium
import platform.UIKit.UIFontWeightSemibold
import platform.UIKit.UIGraphicsGetCurrentContext
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.drawAtPoint
import platform.UIKit.size

@OptIn(ExperimentalForeignApi::class)
fun TempoArtwork.image(size: CValue<CGSize>): UIImage {
    val side = size.useContents { min(width, height) }.takeIf { it > 0.0 } ?: DEFAULT_SIDE
    return UIGraphicsImageRenderer(size = CGSizeMake(side, side)).imageWithActions {
        BACKGROUND_COLOR.setFill()
        UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, side, side)).fill()

        strip?.let { drawStrip(it, side) }
        drawTempo(side)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun TempoArtwork.drawTempo(side: Double) {
    val inset = side * INSET
    val maxWidth = side - inset * 2
    val tempo = text(bpm.value.toString(), side * TEMPO_SIZE, UIFontWeightSemibold, TEMPO_COLOR, maxWidth)
    val captionText = if (side > MIN_CAPTION_SIDE) {
        text(caption, side * CAPTION_SIZE, UIFontWeightMedium, CAPTION_COLOR, maxWidth)
    } else {
        null
    }

    val areaHeight = if (strip != null) side * (1 - STRIP_HEIGHT) - inset else side
    val tempoHeight = tempo.height()
    val top = (areaHeight - tempoHeight - (captionText?.height() ?: 0.0)) / 2
    tempo.drawAtPoint(CGPointMake((side - tempo.width()) / 2, top))
    captionText?.drawAtPoint(CGPointMake((side - captionText.width()) / 2, top + tempoHeight))
}

@OptIn(ExperimentalForeignApi::class)
private fun drawStrip(strip: TempoArtwork.Strip, side: Double) {
    if (strip.segments.isEmpty()) return
    val inset = side * INSET
    val width = side - inset * 2
    val height = side * STRIP_HEIGHT
    val top = side - inset - height
    val gap = min(side * STRIP_GAP, width / strip.segments.size / 4)

    strip.segments.forEachIndexed { index, segment ->
        val left = inset + segment.start * width
        val segmentWidth = (segment.end - segment.start) * width - if (index == strip.segments.lastIndex) 0.0 else gap
        if (segmentWidth <= 0) return@forEachIndexed

        val radius = min(side * STRIP_CORNER_RADIUS, segmentWidth / 3)
        val shape = UIBezierPath.bezierPathWithRoundedRect(CGRectMake(left, top, segmentWidth, height), cornerRadius = radius)
        val fillHeight = height * segment.fillLevel

        EMPTY_COLOR.setFill()
        shape.fill()
        CGContextSaveGState(UIGraphicsGetCurrentContext())
        shape.addClip()
        (if (index == strip.cueIndex) CURRENT_CUE_COLOR else OTHER_CUE_COLOR).setFill()
        UIBezierPath.bezierPathWithRect(CGRectMake(left, top + height - fillHeight, segmentWidth, fillHeight)).fill()
        CGContextRestoreGState(UIGraphicsGetCurrentContext())
    }
}

@OptIn(BetaInteropApi::class)
private fun text(value: String, fontSize: Double, weight: UIFontWeight, color: UIColor, maxWidth: Double): NSAttributedString {
    fun textOfSize(size: Double) = NSAttributedString.create(
        string = value,
        attributes = mapOf<Any?, Any?>(
            NSFontAttributeName to UIFont.monospacedDigitSystemFontOfSize(size, weight = weight),
            NSForegroundColorAttributeName to color,
        ),
    )

    val text = textOfSize(fontSize)
    val width = text.width()
    return if (width > maxWidth) textOfSize(fontSize * maxWidth / width) else text
}

@OptIn(ExperimentalForeignApi::class)
private fun NSAttributedString.width(): Double = size().useContents { width }

@OptIn(ExperimentalForeignApi::class)
private fun NSAttributedString.height(): Double = size().useContents { height }

private fun color(rgb: Int, alpha: Double = 1.0) = UIColor(
    red = (rgb shr 16 and 0xFF) / 255.0,
    green = (rgb shr 8 and 0xFF) / 255.0,
    blue = (rgb and 0xFF) / 255.0,
    alpha = alpha,
)

private val BACKGROUND_COLOR = color(0x1B1A1A)
private val TEMPO_COLOR = color(0xEFEEEE)
private val CAPTION_COLOR = color(0xAFAEAE)
private val CURRENT_CUE_COLOR = color(0xC23B3B)
private val OTHER_CUE_COLOR = color(0x982D2D, alpha = 0.42)
private val EMPTY_COLOR = color(0xEFEEEE, alpha = 0.12)

private const val DEFAULT_SIDE = 600.0
private const val MIN_CAPTION_SIDE = 120.0
private const val TEMPO_SIZE = 0.4
private const val CAPTION_SIZE = 0.09
private const val INSET = 0.09
private const val STRIP_HEIGHT = 0.2
private const val STRIP_GAP = 0.012
private const val STRIP_CORNER_RADIUS = 0.018
