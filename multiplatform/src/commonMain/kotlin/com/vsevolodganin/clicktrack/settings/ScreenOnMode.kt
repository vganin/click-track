package com.vsevolodganin.clicktrack.settings

enum class ScreenOnMode {
    OFF,
    WHEN_PLAYING,
    WHEN_APP_IS_OPEN,
}

val ScreenOnMode.allowsBeatEffects: Boolean get() = this != ScreenOnMode.OFF

fun ScreenOnMode.keepsScreenOn(isPlaying: Boolean): Boolean = when (this) {
    ScreenOnMode.OFF -> false
    ScreenOnMode.WHEN_PLAYING -> isPlaying
    ScreenOnMode.WHEN_APP_IS_OPEN -> true
}
