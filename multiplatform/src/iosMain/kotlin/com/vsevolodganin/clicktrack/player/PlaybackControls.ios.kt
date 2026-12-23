package com.vsevolodganin.clicktrack.player

import clicktrack.multiplatform.generated.resources.Res
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_both_description
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_live_activity
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_live_activity_description
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_player
import clicktrack.multiplatform.generated.resources.settings_lock_screen_controls_player_description
import clicktrack.multiplatform.generated.resources.settings_playback_controls_both

actual val defaultPlaybackControls: PlaybackControls = PlaybackControls.PLAYER

actual val availablePlaybackControls: List<PlaybackControls> = listOf(
    PlaybackControls.PLAYER,
    PlaybackControls.NOTIFICATION,
    PlaybackControls.BOTH,
)

actual val playbackControlsTexts = PlaybackControlsTexts(
    title = Res.string.settings_lock_screen_controls,
    notification = PlaybackControlsTexts.Option(
        label = Res.string.settings_lock_screen_controls_live_activity,
        description = Res.string.settings_lock_screen_controls_live_activity_description,
    ),
    player = PlaybackControlsTexts.Option(
        label = Res.string.settings_lock_screen_controls_player,
        description = Res.string.settings_lock_screen_controls_player_description,
    ),
    both = PlaybackControlsTexts.Option(
        label = Res.string.settings_playback_controls_both,
        description = Res.string.settings_lock_screen_controls_both_description,
    ),
)
