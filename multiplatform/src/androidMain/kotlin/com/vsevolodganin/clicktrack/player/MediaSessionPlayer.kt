package com.vsevolodganin.clicktrack.player

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.vsevolodganin.clicktrack.model.PlayProgress
import kotlin.time.Duration

@OptIn(UnstableApi::class)
class MediaSessionPlayer(
    looper: Looper,
    private val onPlayWhenReadyChange: (playWhenReady: Boolean) -> Unit,
    private val onPreviousCue: () -> Unit,
    private val onNextCue: () -> Unit,
    private val onStop: () -> Unit,
) : SimpleBasePlayer(looper) {

    data class Content(
        val title: String,
        val subtitle: String,
        val isPaused: Boolean,
        val canChangeCue: Boolean = false,
        val artwork: MediaArtwork? = null,
        val duration: Duration? = null,
    )

    private var content: Content? = null
    private var progress: PlayProgress? = null

    fun setContent(content: Content?) {
        if (this.content == content) return
        this.content = content
        invalidateState()
    }

    fun setProgress(progress: PlayProgress?) {
        if (this.progress == progress) return
        this.progress = progress
        invalidateState()
    }

    override fun getState(): State {
        val content = content ?: return State.Builder()
            .setAvailableCommands(Player.Commands.EMPTY)
            .setPlaybackState(STATE_IDLE)
            .build()

        return State.Builder()
            .setAvailableCommands(if (content.canChangeCue) COMMANDS_WITH_CUES else COMMANDS)
            .setPlaylist(
                listOf(
                    MediaItemData.Builder(MEDIA_ITEM_UID)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(content.title)
                                .setArtist(content.subtitle)
                                .setArtworkData(content.artwork?.data, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                                .build(),
                        )
                        .setDurationUs(content.duration?.inWholeMicroseconds ?: C.TIME_UNSET)
                        .setIsSeekable(false)
                        .build(),
                ),
            )
            .setContentPositionMs(positionSupplier(content.duration, progress))
            .setPlaybackState(STATE_READY)
            .setPlayWhenReady(!content.isPaused, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .build()
    }

    private fun positionSupplier(duration: Duration?, progress: PlayProgress?): PositionSupplier {
        if (duration == null || progress == null) return PositionSupplier.ZERO
        return PositionSupplier { progress.realPosition.coerceIn(Duration.ZERO, duration).inWholeMilliseconds }
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        onPlayWhenReadyChange(playWhenReady)
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        when (seekCommand) {
            COMMAND_SEEK_TO_PREVIOUS -> onPreviousCue()
            COMMAND_SEEK_TO_NEXT -> onNextCue()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        onStop()
        return Futures.immediateVoidFuture()
    }

    private companion object {
        const val MEDIA_ITEM_UID = "playing_now"

        val COMMANDS: Player.Commands = Player.Commands.Builder()
            .addAll(
                COMMAND_PLAY_PAUSE,
                COMMAND_STOP,
                COMMAND_GET_CURRENT_MEDIA_ITEM,
                COMMAND_GET_METADATA,
                COMMAND_GET_TIMELINE,
            )
            .build()

        val COMMANDS_WITH_CUES: Player.Commands = COMMANDS.buildUpon()
            .addAll(COMMAND_SEEK_TO_PREVIOUS, COMMAND_SEEK_TO_NEXT)
            .build()
    }
}
