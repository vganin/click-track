package com.vsevolodganin.clicktrack.player

import android.os.Build
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_playback_controls
import clicktrack.multiplatform.generated.resources.settings_playback_controls_both
import clicktrack.multiplatform.generated.resources.settings_playback_controls_notification
import clicktrack.multiplatform.generated.resources.settings_playback_controls_system_player

actual val defaultPlaybackControls: PlaybackControls = PlaybackControls.NOTIFICATION

actual val availablePlaybackControls: List<PlaybackControls>
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        PlaybackControls.entries
    } else {
        listOf(PlaybackControls.NOTIFICATION, PlaybackControls.PLAYER)
    }

actual val playbackControlsTexts = PlaybackControlsTexts(
    title = Res.string.settings_playback_controls,
    notification = Res.string.settings_playback_controls_notification,
    player = Res.string.settings_playback_controls_system_player,
    both = Res.string.settings_playback_controls_both,
    description = null,
)
