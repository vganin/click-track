package com.vsevolodganin.clicktrack.player

import org.jetbrains.compose.resources.StringResource

enum class PlaybackControls(val showsNotification: Boolean, val showsPlayer: Boolean) {
    NOTIFICATION(showsNotification = true, showsPlayer = false),
    PLAYER(showsNotification = false, showsPlayer = true),
    BOTH(showsNotification = true, showsPlayer = true),
}

data class PlaybackControlsTexts(
    val title: StringResource,
    val notification: StringResource,
    val player: StringResource,
    val both: StringResource,
    val description: StringResource?,
)

expect val defaultPlaybackControls: PlaybackControls

expect val availablePlaybackControls: List<PlaybackControls>

expect val playbackControlsTexts: PlaybackControlsTexts

fun PlaybackControls.orAvailable(available: List<PlaybackControls> = availablePlaybackControls): PlaybackControls {
    return if (this in available) this else defaultPlaybackControls
}
