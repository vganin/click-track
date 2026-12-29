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
        color(TempoArtworkDesign.BACKGROUND_COLOR).setFill()
        UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, side, side)).fill()

        strip?.let { drawStrip(it, side) }
        drawTempo(side)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun TempoArtwork.drawTempo(side: Double) {
    val inset = side * TempoArtworkDesign.INSET
    val maxWidth = side - inset * 2
    val tempo =
        text(bpm.value.toString(), side * TempoArtworkDesign.TEMPO_SIZE, UIFontWeightSemibold, TempoArtworkDesign.TEMPO_COLOR, maxWidth)
    val captionText = if (side > MIN_CAPTION_SIDE) {
        text(caption, side * TempoArtworkDesign.CAPTION_SIZE, UIFontWeightMedium, TempoArtworkDesign.CAPTION_COLOR, maxWidth)
    } else {
        null
    }

    val tempoHeight = tempo.height()
    val top = TempoArtworkDesign.textTop(strip != null, side, tempoHeight + (captionText?.height() ?: 0.0))
    tempo.drawAtPoint(CGPointMake((side - tempo.width()) / 2, top))
    captionText?.drawAtPoint(CGPointMake((side - captionText.width()) / 2, top + tempoHeight))
}

@OptIn(ExperimentalForeignApi::class)
private fun drawStrip(strip: TempoArtwork.Strip, side: Double) {
    TempoArtworkDesign.stripBars(strip, side).forEach { bar ->
        val shape = UIBezierPath.bezierPathWithRoundedRect(
            rect = CGRectMake(bar.left, bar.top, bar.width, bar.height),
            cornerRadius = bar.cornerRadius,
        )
        color(TempoArtworkDesign.EMPTY_COLOR).setFill()
        shape.fill()
        CGContextSaveGState(UIGraphicsGetCurrentContext())
        shape.addClip()
        color(bar.fillColor).setFill()
        val right = bar.left + bar.width
        val bottom = bar.top + bar.height
        UIBezierPath().apply {
            moveToPoint(CGPointMake(bar.left, bar.fillStartTop))
            addLineToPoint(CGPointMake(right, bar.fillEndTop))
            addLineToPoint(CGPointMake(right, bottom))
            addLineToPoint(CGPointMake(bar.left, bottom))
            closePath()
        }.fill()
        CGContextRestoreGState(UIGraphicsGetCurrentContext())
    }
}

@OptIn(BetaInteropApi::class)
private fun text(value: String, fontSize: Double, weight: UIFontWeight, color: Int, maxWidth: Double): NSAttributedString {
    fun textOfSize(size: Double) = NSAttributedString.create(
        string = value,
        attributes = mapOf<Any?, Any?>(
            NSFontAttributeName to UIFont.monospacedDigitSystemFontOfSize(size, weight = weight),
            NSForegroundColorAttributeName to color(color),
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

private fun color(argb: Int) = UIColor(
    red = (argb shr 16 and 0xFF) / 255.0,
    green = (argb shr 8 and 0xFF) / 255.0,
    blue = (argb and 0xFF) / 255.0,
    alpha = (argb ushr 24) / 255.0,
)

private const val DEFAULT_SIDE = 600.0
private const val MIN_CAPTION_SIDE = 120.0
