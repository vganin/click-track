package com.vsevolodganin.clicktrack.testutil

import com.vsevolodganin.clicktrack.player.PlaybackActivity
import com.vsevolodganin.clicktrack.player.PlaybackActivityState

class FakePlaybackActivity(
    private val isAvailable: Boolean = true,
    private val isAccepted: Boolean = true,
) : PlaybackActivity {
    var shown: PlaybackActivityState? = null
    var showCount = 0
    var onToggle: () -> Unit = {}
    var onAvailabilityChange: (Boolean) -> Unit = {}

    override fun handleToggle(onToggle: () -> Unit) {
        this.onToggle = onToggle
    }

    override fun observeAvailability(onChange: (Boolean) -> Unit) {
        onAvailabilityChange = onChange
        onChange(isAvailable)
    }

    override fun show(state: PlaybackActivityState): Boolean {
        showCount++
        if (isAccepted) shown = state
        return isAccepted
    }

    override fun end() {
        shown = null
    }
}
