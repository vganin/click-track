package com.vsevolodganin.clicktrack.calibration

import kotlinx.coroutines.flow.StateFlow

interface AudioOffsetCalibrationViewModel {
    val state: StateFlow<AudioOffsetCalibrationState>

    fun onBackClick()

    fun onTap()

    fun onStartOverClick()

    fun onSaveClick()

    fun onResetClick()
}
