package com.vsevolodganin.clicktrack.export

import android.app.Application
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import com.vsevolodganin.clicktrack.di.component.MainControllerScope
import com.vsevolodganin.clicktrack.player.AudioFocusManager
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.log.Logger
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

interface ExportPreviewPlayer {
    suspend fun play(file: Uri)
}

@ContributesBinding(MainControllerScope::class)
@Inject
class ExportPreviewPlayerImpl(
    private val application: Application,
    audioManager: AudioManager,
    private val userPreferences: UserPreferencesRepository,
    private val logger: Logger,
) : ExportPreviewPlayer {
    private val audioFocusManager = AudioFocusManager(audioManager)

    override suspend fun play(file: Uri) {
        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            withContext(Dispatchers.IO) {
                player.setDataSource(application, file)
                player.prepare()
            }
            playWithAudioFocus(player)
        } catch (e: IOException) {
            logger.logError(TAG, "Failed to play the export", e)
        } finally {
            player.release()
        }
    }

    private suspend fun playWithAudioFocus(player: MediaPlayer) {
        if (userPreferences.ignoreAudioFocus.value) return player.playToEnd()
        if (!audioFocusManager.requestAudioFocus()) return
        try {
            coroutineScope {
                val playback = launch { player.playToEnd() }
                val focusLoss = launch {
                    audioFocusManager.hasFocus().first { hasFocus -> !hasFocus }
                    playback.cancel()
                }
                playback.join()
                focusLoss.cancel()
            }
        } finally {
            audioFocusManager.releaseAudioFocus()
        }
    }

    private suspend fun MediaPlayer.playToEnd() {
        val end = CompletableDeferred<Unit>()
        setOnCompletionListener { end.complete(Unit) }
        setOnErrorListener { _, what, extra ->
            logger.logError(TAG, "Failed to play the export: $what, $extra")
            end.complete(Unit)
        }
        start()
        end.await()
    }

    private companion object {
        const val TAG = "ExportPreviewPlayer"
    }
}
