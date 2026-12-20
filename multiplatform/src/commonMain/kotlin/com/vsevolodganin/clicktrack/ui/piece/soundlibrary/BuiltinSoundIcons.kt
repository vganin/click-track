package com.vsevolodganin.clicktrack.ui.piece.soundlibrary

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import com.vsevolodganin.clicktrack.model.BuiltinClickSounds

val BuiltinClickSounds.icon: ImageVector
    get() = when (this) {
        BuiltinClickSounds.BEEP -> BeepIcon
        BuiltinClickSounds.CLAVES -> ClavesIcon
        BuiltinClickSounds.COWBELL -> CowbellIcon
        BuiltinClickSounds.DRUMS -> DrumsIcon
    }

private val BeepIcon by lazy { strokeIcon("M2 12c1.7-5 3.3-5 5 0s3.3 5 5 0 3.3-5 5 0 3.3 5 5 0") }
private val ClavesIcon by lazy { strokeIcon("M5 17L17 5M8 20L20 8M4 6l2 2M18 16l2 2") }
private val CowbellIcon by lazy { strokeIcon("M8.5 4h7l3 13h-13zM12 17v3M10 2h4") }
private val DrumsIcon by lazy {
    strokeIcon("M4 10c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3zM4 10v6c0 1.7 3.6 3 8 3s8-1.3 8-3v-6M9 3l3 5M15 3l-3 5")
}

private fun strokeIcon(pathData: String): ImageVector {
    return ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
}
