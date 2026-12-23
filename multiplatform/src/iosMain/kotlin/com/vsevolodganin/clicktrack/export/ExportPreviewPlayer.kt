package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.player.AudioSession
import com.vsevolodganin.clicktrack.player.playsWithOtherAudio
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioPlayerDelegateProtocol
import platform.Foundation.NSURL
import platform.darwin.NSObject

interface ExportPreviewPlayer {
    suspend fun play(file: NSURL)
}

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportPreviewPlayerImpl(
    private val audioSession: AudioSession,
    private val userPreferences: UserPreferencesRepository,
) : ExportPreviewPlayer {

    @OptIn(ExperimentalForeignApi::class)
    override suspend fun play(file: NSURL) {
        val player = AVAudioPlayer(contentsOfURL = file, error = null)
        audioSession.configure(mixWithOthers = userPreferences.playsWithOtherAudio)
        audioSession.activate(AudioSession.User.EXPORT_PREVIEW)
        try {
            merge(player.playToEnd(), audioSession.interruptions(), audioSession.outputDisconnections()).first()
        } finally {
            player.stop()
            audioSession.deactivate(AudioSession.User.EXPORT_PREVIEW)
        }
    }

    private fun AVAudioPlayer.playToEnd(): Flow<Unit> = callbackFlow {
        val finishDelegate = FinishDelegate { trySend(Unit) }
        delegate = finishDelegate
        if (!play()) trySend(Unit)
        awaitClose { if (delegate === finishDelegate) delegate = null }
    }

    private class FinishDelegate(private val onFinish: () -> Unit) : NSObject(), AVAudioPlayerDelegateProtocol {
        override fun audioPlayerDidFinishPlaying(player: AVAudioPlayer, successfully: Boolean) = onFinish()
    }
}
