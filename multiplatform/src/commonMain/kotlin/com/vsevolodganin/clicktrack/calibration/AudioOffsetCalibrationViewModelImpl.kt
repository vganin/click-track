package com.vsevolodganin.clicktrack.calibration

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.doOnPause
import com.vsevolodganin.clicktrack.ScreenStackNavigation
import com.vsevolodganin.clicktrack.model.ClickTrackId
import com.vsevolodganin.clicktrack.model.interval
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.player.PlayerServiceAccess
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import com.vsevolodganin.clicktrack.utils.decompose.coroutineScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlin.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@AssistedInject
class AudioOffsetCalibrationViewModelImpl(
    @Assisted componentContext: ComponentContext,
    private val navigation: ScreenStackNavigation,
    private val userPreferences: UserPreferencesRepository,
    private val playerServiceAccess: PlayerServiceAccess,
) : AudioOffsetCalibrationViewModel, ComponentContext by componentContext {

    @AssistedFactory
    fun interface Factory {
        fun create(
            componentContext: ComponentContext,
        ): AudioOffsetCalibrationViewModelImpl
    }

    private val scope = coroutineScope()

    private val deviations = MutableStateFlow(emptyList<Duration>())

    private val calibrationPlayback: StateFlow<PlaybackState?> = playerServiceAccess.playbackState()
        .map { playbackState -> playbackState?.takeIf { it.id == ClickTrackId.Builtin.Calibration } }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override val state: StateFlow<AudioOffsetCalibrationState> = combine(
        calibrationPlayback,
        deviations,
        userPreferences.visualOffset.flow,
    ) { playback, deviations, savedOffset ->
        buildState(playback, deviations, savedOffset)
    }.stateIn(
        scope,
        SharingStarted.Eagerly,
        buildState(null, emptyList(), userPreferences.visualOffset.value),
    )

    init {
        lifecycle.doOnPause { stopCalibrationPlayback() }
    }

    override fun onBackClick() = navigation.pop()

    override fun onTap() {
        val playback = calibrationPlayback.value
        when {
            playback == null -> {
                deviations.value = emptyList()
                playerServiceAccess.start(ClickTrackId.Builtin.Calibration)
            }
            deviations.value.size >= CALIBRATION_TAP_COUNT -> deviations.value = emptyList()
            else -> {
                val deviation = tapDeviation(playback.progress.signedPosition, CALIBRATION_BPM.interval)
                deviations.value += deviation
                if (deviations.value.size >= CALIBRATION_TAP_COUNT) stopCalibrationPlayback()
            }
        }
    }

    override fun onStartOverClick() {
        deviations.value = emptyList()
    }

    override fun onSaveClick() {
        if (deviations.value.size < CALIBRATION_TAP_COUNT) return
        val measured = measuredVisualOffset(userPreferences.visualOffset.value, deviations.value) ?: return
        userPreferences.visualOffset.value = measured
        stopCalibrationPlayback()
        navigation.pop()
    }

    override fun onResetClick() {
        userPreferences.visualOffset.reset()
        deviations.value = emptyList()
    }

    private fun stopCalibrationPlayback() {
        if (calibrationPlayback.value != null) {
            playerServiceAccess.stop()
        }
    }

    private fun buildState(playback: PlaybackState?, deviations: List<Duration>, savedOffset: Duration): AudioOffsetCalibrationState {
        val isComplete = deviations.size >= CALIBRATION_TAP_COUNT
        return AudioOffsetCalibrationState(
            isPlaying = playback != null,
            tapCount = deviations.size,
            requiredTapCount = CALIBRATION_TAP_COUNT,
            savedOffset = savedOffset,
            measuredOffset = if (isComplete) measuredVisualOffset(savedOffset, deviations) else null,
        )
    }
}
