package com.vsevolodganin.clicktrack.play

import com.vsevolodganin.clicktrack.export.InAppExport
import com.vsevolodganin.clicktrack.model.CueSection
import kotlin.time.Duration
import kotlinx.coroutines.flow.StateFlow

interface PlayClickTrackViewModel {
    val state: StateFlow<PlayClickTrackState?>
    val inAppExport: InAppExport

    fun onBackClick()

    fun onTogglePlay()

    fun onStop()

    fun onSeek(position: Duration)

    fun onPreviousCue()

    fun onNextCue()

    fun onLoopChange(isLooped: Boolean)

    fun onSectionChange(section: CueSection)

    fun onContinue()

    fun onEditClick()

    fun onRemoveClick()

    fun onDuplicateClick()

    fun onShareClick()

    fun onExportClick()
}
