package com.vsevolodganin.clicktrack.player

interface PlaybackActivity {
    fun handleActions(onAction: (PlayingNowAction) -> Unit)

    fun observeAvailability(onChange: (Boolean) -> Unit)

    fun show(state: PlaybackActivityState): Boolean

    fun end()
}

data class PlaybackActivityState(
    val bpm: Int,
    val trackName: String?,
    val title: String,
    val caption: String,
    val isPaused: Boolean,
    val buttons: List<PlayingNowButton>,
    val staleToggleLabel: String,
    val tempoStep: Int,
    val url: String,
    val track: Track?,
) {
    data class Track(
        val strip: List<Int>,
        val cueIndex: Int,
        val nextLabel: String,
        val cueDurationSeconds: Double,
        val cueRemainingSeconds: Double?,
    )
}
