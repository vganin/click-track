package com.vsevolodganin.clicktrack.export

import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class ExportListening(
    private val scope: CoroutineScope,
    private val states: MutableStateFlow<Map<ClickTrackId.Database, ExportState>>,
    private val playerServiceAccess: PlayerServiceAccess,
) {
    private var job: Job? = null

    fun toggle(id: ClickTrackId.Database, play: suspend () -> Unit) {
        val isListening = (states.value[id] as? ExportState.Finished)?.isListening == true
        stop()
        if (isListening) return
        job = scope.launch {
            setListening(id, true)
            try {
                playerServiceAccess.pause()
                withTimeoutOrNull(PAUSE_TIMEOUT) { isClickTrackPlaying().first { !it } } ?: return@launch
                val stopOnPlayback = launch {
                    isClickTrackPlaying().first { it }
                    stop()
                }
                play()
                stopOnPlayback.cancel()
            } finally {
                setListening(id, false)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun isClickTrackPlaying() = playerServiceAccess.playbackState().map { it?.progress?.isPaused == false }

    private fun setListening(id: ClickTrackId.Database, isListening: Boolean) {
        states.update { states ->
            val state = states[id] as? ExportState.Finished ?: return@update states
            states + (id to state.copy(isListening = isListening))
        }
    }

    private companion object {
        val PAUSE_TIMEOUT = 2.seconds
    }
}
