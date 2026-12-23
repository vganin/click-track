package com.vsevolodganin.clicktrack.player

import android.os.Build
import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_playback_controls
import clicktrack.multiplatform.generated.resources.settings_playback_controls_both
import clicktrack.multiplatform.generated.resources.settings_playback_controls_both_description
import clicktrack.multiplatform.generated.resources.settings_playback_controls_notification
import clicktrack.multiplatform.generated.resources.settings_playback_controls_notification_description
import clicktrack.multiplatform.generated.resources.settings_playback_controls_system_player
import clicktrack.multiplatform.generated.resources.settings_playback_controls_system_player_description

actual val defaultPlaybackControls: PlaybackControls = PlaybackControls.NOTIFICATION

actual val availablePlaybackControls: List<PlaybackControls>
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        PlaybackControls.entries
    } else {
        listOf(PlaybackControls.NOTIFICATION, PlaybackControls.PLAYER)
    }

actual val playbackControlsTexts = PlaybackControlsTexts(
    title = Res.string.settings_playback_controls,
    notification = PlaybackControlsTexts.Option(
        label = Res.string.settings_playback_controls_notification,
        description = Res.string.settings_playback_controls_notification_description,
    ),
    player = PlaybackControlsTexts.Option(
        label = Res.string.settings_playback_controls_system_player,
        description = Res.string.settings_playback_controls_system_player_description,
    ),
    both = PlaybackControlsTexts.Option(
        label = Res.string.settings_playback_controls_both,
        description = Res.string.settings_playback_controls_both_description,
    ),
)
