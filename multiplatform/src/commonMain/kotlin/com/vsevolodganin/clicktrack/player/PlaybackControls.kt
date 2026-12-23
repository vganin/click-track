package com.vsevolodganin.clicktrack.player

import org.jetbrains.compose.resources.StringResource

enum class PlaybackControls(val showsNotification: Boolean, val showsPlayer: Boolean) {
    NOTIFICATION(showsNotification = true, showsPlayer = false),
    PLAYER(showsNotification = false, showsPlayer = true),
    BOTH(showsNotification = true, showsPlayer = true),
}

data class PlaybackControlsTexts(
    val title: StringResource,
    val notification: Option,
    val player: Option,
    val both: Option,
) {
    data class Option(val label: StringResource, val description: StringResource)

    fun of(controls: PlaybackControls): Option = when (controls) {
        PlaybackControls.NOTIFICATION -> notification
        PlaybackControls.PLAYER -> player
        PlaybackControls.BOTH -> both
    }
}

expect val defaultPlaybackControls: PlaybackControls

expect val availablePlaybackControls: List<PlaybackControls>

expect val playbackControlsTexts: PlaybackControlsTexts

fun PlaybackControls.orAvailable(available: List<PlaybackControls> = availablePlaybackControls): PlaybackControls {
    return if (this in available) this else defaultPlaybackControls
}
