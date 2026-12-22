package com.vsevolodganin.clicktrack.utils.compose

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlin.math.atan2

suspend fun PointerInputScope.detectRadialDragGesture(onRadialDrag: (Float) -> Unit) {
    detectDragGestures(
        onDrag = { change, _ ->
            change.consume()
            onRadialDrag.invoke(angleChange(change))
        },
    )
}

fun PointerInputScope.angleChange(change: PointerInputChange): Float {
    val center = Offset(x = size.width / 2f, y = size.height / 2f)
    return angleBetween(change.previousPosition - center, change.position - center)
}

fun PointerInputScope.angleFromTop(position: Offset): Float {
    val center = Offset(x = size.width / 2f, y = size.height / 2f)
    return angleBetween(from = Offset(x = 0f, y = -1f), to = position - center).mod(360f)
}

private fun angleBetween(from: Offset, to: Offset): Float {
    val dot = from.x * to.x + from.y * to.y
    val det = from.x * to.y - from.y * to.x
    return atan2(det, dot).toDegrees()
}
