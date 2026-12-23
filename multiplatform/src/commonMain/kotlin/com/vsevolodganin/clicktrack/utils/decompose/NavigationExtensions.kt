package com.vsevolodganin.clicktrack.utils.decompose

import com.arkivanov.decompose.router.stack.navigate
import com.vsevolodganin.clicktrack.ScreenConfiguration
import com.vsevolodganin.clicktrack.ScreenStackNavigation

fun ScreenStackNavigation.resetTo(config: ScreenConfiguration) {
    navigate { stack ->
        val editIndex = stack.indexOfLast { it is ScreenConfiguration.EditClickTrack }
        val keptScreens = stack.take(editIndex.coerceAtLeast(0) + 1)
        keptScreens - config + config
    }
}

fun ScreenStackNavigation.pushIfUnique(config: ScreenConfiguration) {
    navigate(transformer = { stack -> stack - config + config })
}
