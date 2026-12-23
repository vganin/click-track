package com.vsevolodganin.clicktrack.player

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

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
    )

    private var content: Content? = null

    fun setContent(content: Content?) {
        if (this.content == content) return
        this.content = content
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
                                .build(),
                        )
                        .build(),
                ),
            )
            .setPlaybackState(STATE_READY)
            .setPlayWhenReady(!content.isPaused, PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .build()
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
