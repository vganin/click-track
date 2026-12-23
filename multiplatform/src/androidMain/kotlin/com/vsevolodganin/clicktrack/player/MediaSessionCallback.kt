package com.vsevolodganin.clicktrack.player

import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

@OptIn(UnstableApi::class)
class MediaSessionCallback(private val onTempoChange: (difference: Int) -> Unit) : MediaSession.Callback {
    override fun onConnectAsync(session: MediaSession, controller: MediaSession.ControllerInfo): ListenableFuture<ConnectionResult> {
        val result = ConnectionResult.AcceptedResultBuilder(session, controller)
            .setAvailablePlayerCommands(ConnectionResult.DEFAULT_PLAYER_COMMANDS)
        if (session.isMediaNotificationController(controller)) {
            result.setAvailableSessionCommands(
                ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SLOWER_COMMAND)
                    .add(FASTER_COMMAND)
                    .build(),
            )
        }
        return Futures.immediateFuture(result.build())
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        when (customCommand) {
            SLOWER_COMMAND -> onTempoChange(-PLAYING_NOW_TEMPO_STEP)
            FASTER_COMMAND -> onTempoChange(PLAYING_NOW_TEMPO_STEP)
            else -> return super.onCustomCommand(session, controller, customCommand, args)
        }
        return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
    }
}
