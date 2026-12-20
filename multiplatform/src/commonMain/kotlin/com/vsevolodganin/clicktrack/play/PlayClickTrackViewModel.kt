package com.vsevolodganin.clicktrack.play

import kotlinx.coroutines.flow.StateFlow

interface PlayClickTrackViewModel {
    val state: StateFlow<PlayClickTrackState?>

    fun onBackClick()

    fun onTogglePlayPause()

    fun onStopClick()

    fun onPreviousCueClick()

    fun onNextCueClick()

    fun onSeek(progress: Double)

    fun onToggleLoop()

    fun onEditClick()

    fun onRemoveClick()

    fun onExportClick()

    fun onCancelExportClick()
}
