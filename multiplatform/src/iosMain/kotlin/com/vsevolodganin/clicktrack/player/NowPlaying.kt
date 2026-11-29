package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.awaitCancellation
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

@SingleIn(PlayerServiceScope::class)
@Inject
class NowPlaying {
    private val infoCenter = MPNowPlayingInfoCenter.defaultCenter()
    private val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

    fun show(title: String, isPaused: Boolean) {
        infoCenter.nowPlayingInfo = mapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to title,
            MPNowPlayingInfoPropertyPlaybackRate to if (isPaused) 0.0 else 1.0,
        )
    }

    fun hide() {
        infoCenter.nowPlayingInfo = null
    }

    suspend fun handleCommands(
        onPlay: () -> Unit,
        onPause: () -> Unit,
        onTogglePlayPause: () -> Unit,
        onStop: () -> Unit,
    ): Nothing {
        val handlers = listOf(
            commandCenter.playCommand to onPlay,
            commandCenter.pauseCommand to onPause,
            commandCenter.togglePlayPauseCommand to onTogglePlayPause,
            commandCenter.stopCommand to onStop,
        )
        val targets = handlers.map { (command, action) ->
            command.enabled = true
            command to command.addTargetWithHandler {
                action()
                MPRemoteCommandHandlerStatusSuccess
            }
        }
        try {
            awaitCancellation()
        } finally {
            targets.forEach { (command: MPRemoteCommand, target) -> command.removeTarget(target) }
        }
    }
}
