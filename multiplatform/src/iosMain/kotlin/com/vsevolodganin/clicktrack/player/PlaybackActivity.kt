package com.vsevolodganin.clicktrack.player

interface PlaybackActivity {
    fun handleToggle(onToggle: () -> Unit)

    fun observeAvailability(onChange: (Boolean) -> Unit)

    fun show(state: PlaybackActivityState): Boolean

    fun end()
}

data class PlaybackActivityState(
    val bpm: Int?,
    val title: String,
    val caption: String,
    val toggleLabel: String,
    val url: String,
    val strip: List<Int>,
    val remainingSeconds: Double?,
)
