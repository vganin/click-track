package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGSizeMake
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

@SingleIn(PlayerServiceScope::class)
@Inject
class NowPlaying {
    interface CommandHandler {
        fun onPlay()

        fun onPause()

        fun onTogglePlayPause()

        fun onStop()

        fun onPreviousCue()

        fun onNextCue()

        fun onSeek(position: Duration)
    }

    private val infoCenter = MPNowPlayingInfoCenter.defaultCenter()
    private val commandCenter = MPRemoteCommandCenter.sharedCommandCenter()

    private var commandHandler: CommandHandler? = null
    private var commandTargets: List<Pair<MPRemoteCommand, Any>> = emptyList()

    private var shownArtwork: Pair<TempoArtwork, MPMediaItemArtwork>? = null

    fun setCommandHandler(handler: CommandHandler) {
        commandHandler = handler
    }

    fun show(content: NowPlayingContent) {
        addCommandTargets()
        val track = content.track
        infoCenter.nowPlayingInfo = buildMap<Any?, Any?> {
            put(MPMediaItemPropertyTitle, content.title)
            put(MPMediaItemPropertyArtist, content.subtitle)
            put(MPMediaItemPropertyArtwork, mediaItemArtwork(content.artwork))
            put(MPNowPlayingInfoPropertyPlaybackRate, if (content.isPaused) 0.0 else 1.0)
            if (track != null) {
                put(MPMediaItemPropertyPlaybackDuration, track.duration.toDouble(DurationUnit.SECONDS))
                put(MPNowPlayingInfoPropertyElapsedPlaybackTime, track.position.toDouble(DurationUnit.SECONDS))
            }
        }
        enableTrackCommands(track)
    }

    fun hide() {
        infoCenter.nowPlayingInfo = null
        shownArtwork = null
        removeCommandTargets()
    }

    private fun addCommandTargets() {
        val handler = commandHandler ?: return
        if (commandTargets.isNotEmpty()) return
        val actions = listOf(
            commandCenter.playCommand to handler::onPlay,
            commandCenter.pauseCommand to handler::onPause,
            commandCenter.togglePlayPauseCommand to handler::onTogglePlayPause,
            commandCenter.stopCommand to handler::onStop,
            commandCenter.previousTrackCommand to handler::onPreviousCue,
            commandCenter.nextTrackCommand to handler::onNextCue,
        )
        val actionTargets = actions.map { (command, action) ->
            command to command.addTargetWithHandler {
                action()
                MPRemoteCommandHandlerStatusSuccess
            }
        }
        val seekCommand = commandCenter.changePlaybackPositionCommand
        val seekTarget = seekCommand.addTargetWithHandler { event ->
            if (event is MPChangePlaybackPositionCommandEvent) {
                handler.onSeek(event.positionTime.seconds)
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }
        commandTargets = actionTargets + (seekCommand to seekTarget)
        commandTargets.forEach { (command, _) -> command.enabled = true }
    }

    private fun removeCommandTargets() {
        commandTargets.forEach { (command, target) ->
            command.removeTarget(target)
            command.enabled = false
        }
        commandTargets = emptyList()
    }

    private fun enableTrackCommands(track: NowPlayingContent.Track?) {
        commandCenter.previousTrackCommand.enabled = track != null
        commandCenter.nextTrackCommand.enabled = track?.hasNextCue == true
        commandCenter.changePlaybackPositionCommand.enabled = track != null
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun mediaItemArtwork(artwork: TempoArtwork): MPMediaItemArtwork {
        shownArtwork?.let { (shown, image) -> if (shown == artwork) return image }
        return MPMediaItemArtwork(
            boundsSize = CGSizeMake(ARTWORK_SIDE, ARTWORK_SIDE),
            requestHandler = { size -> artwork.image(size) },
        ).also { shownArtwork = artwork to it }
    }

    private companion object {
        const val ARTWORK_SIDE = 1024.0
    }
}
