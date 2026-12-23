package com.vsevolodganin.clicktrack.ui.piece

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged

class BottomBarHeight {
    var pixels by mutableIntStateOf(0)
}

val LocalBottomBarHeight = staticCompositionLocalOf { BottomBarHeight() }

@Composable
fun Modifier.keepBelowAppMessages(): Modifier {
    val height = LocalBottomBarHeight.current
    DisposableEffect(height) {
        onDispose { height.pixels = 0 }
    }
    return onSizeChanged { height.pixels = it.height }
}
