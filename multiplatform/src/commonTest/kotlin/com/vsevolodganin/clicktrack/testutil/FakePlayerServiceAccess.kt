package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.model.ClickSoundsId
import com.vsevolodganin.clicktrack.model.CueSection
import com.vsevolodganin.clicktrack.model.PlayableId
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePlayerServiceAccess : PlayerServiceAccess {
    sealed interface Call {
        data class Start(val id: PlayableId, val atProgress: Double?, val soundsId: ClickSoundsId?, val section: CueSection? = null) : Call

        data class ChangeSection(val section: CueSection?) : Call

        data object ContinuePastVamp : Call

        data object Pause : Call

        data object Resume : Call

        data object Stop : Call
    }

    val calls = mutableListOf<Call>()
    val playbackState = MutableStateFlow<PlaybackState?>(null)

    override fun start(id: PlayableId, atProgress: Double?, soundsId: ClickSoundsId?, section: CueSection?) {
        calls += Call.Start(id, atProgress, soundsId, section)
    }

    override fun changeSection(section: CueSection?) {
        calls += Call.ChangeSection(section)
    }

    override fun continuePastVamp() {
        calls += Call.ContinuePastVamp
    }

    override fun pause() {
        calls += Call.Pause
    }

    override fun resume() {
        calls += Call.Resume
    }

    override fun stop() {
        calls += Call.Stop
    }

    override fun playbackState(): Flow<PlaybackState?> = playbackState
}
