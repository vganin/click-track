package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_description
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_live_activity
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_player
import clicktrack.multiplatform.generated.resources.settings_playback_controls_both

actual val defaultPlaybackControls: PlaybackControls = PlaybackControls.PLAYER

actual val availablePlaybackControls: List<PlaybackControls> = listOf(
    PlaybackControls.PLAYER,
    PlaybackControls.NOTIFICATION,
    PlaybackControls.BOTH,
)

actual val playbackControlsTexts = PlaybackControlsTexts(
    title = Res.string.settings_lock_screen_controls,
    notification = Res.string.settings_lock_screen_controls_live_activity,
    player = Res.string.settings_lock_screen_controls_player,
    both = Res.string.settings_playback_controls_both,
    description = Res.string.settings_lock_screen_controls_description,
)
