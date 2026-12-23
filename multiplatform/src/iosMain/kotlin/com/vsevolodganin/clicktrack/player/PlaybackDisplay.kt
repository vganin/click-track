package com.vsevolodganin.clicktrack.player

import com.vsevolodganin.clicktrack.di.component.PlayerServiceScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@SingleIn(PlayerServiceScope::class)
@Inject
class PlaybackDisplay(
    private val nowPlaying: NowPlaying,
    private val playbackActivity: PlaybackActivity,
) {
    private val _isActivityAvailable = MutableStateFlow(false)
    val isActivityAvailable: StateFlow<Boolean> get() = _isActivityAvailable

    private var isActivityRejected = false

    init {
        playbackActivity.observeAvailability { _isActivityAvailable.value = it }
    }

    fun show(content: NowPlayingContent, activityState: PlaybackActivityState, controls: PlaybackControls, isMixingWithOthers: Boolean) {
        val canShowPlayer = !isMixingWithOthers
        val isActivityWanted = controls.showsNotification || !canShowPlayer
        val isActivityShown = isActivityWanted && showActivity(activityState)
        if (!isActivityShown) playbackActivity.end()
        val isPlayerShown = !isActivityShown || (controls.showsPlayer && canShowPlayer)
        if (isPlayerShown) nowPlaying.show(content) else nowPlaying.hide()
    }

    private fun showActivity(state: PlaybackActivityState): Boolean {
        if (!isActivityAvailable.value || isActivityRejected) return false
        isActivityRejected = !playbackActivity.show(state)
        return !isActivityRejected
    }

    fun hide() {
        isActivityRejected = false
        playbackActivity.end()
        nowPlaying.hide()
    }
}
