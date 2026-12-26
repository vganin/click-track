package com.vsevolodganin.clicktrack.wear

import android.app.Application
import com.vsevolodganin.clicktrack.di.component.ApplicationScope
import com.vsevolodganin.clicktrack.metronome.BpmMeter
import com.vsevolodganin.clicktrack.model.BeatsPerMinuteOffset
import com.vsevolodganin.clicktrack.player.PlaybackState
import com.vsevolodganin.clicktrack.storage.UserPreferencesRepository
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

@SingleIn(ApplicationScope::class)
@Inject
class WearMetronome(
    private val application: Application,
    private val userPreferences: UserPreferencesRepository,
    private val wearPreferences: WearPreferences,
    private val bpmMeter: BpmMeter,
    audioOutputs: AudioOutputs,
) {
    val playback = MutableStateFlow<PlaybackState?>(null)
    val isPlaying = MutableStateFlow(false)

    val state: Flow<WearMetronomeState> = combine(
        combine(userPreferences.metronomeBpm.flow, userPreferences.metronomeTimeSignature.flow, ::Pair),
        combine(isPlaying, playback, ::Pair),
        wearPreferences.isSoundOn.flow,
        wearPreferences.isVibrationOn.flow,
        audioOutputs.isAvailable,
    ) { (bpm, timeSignature), (isPlaying, playback), isSoundOn, isVibrationOn, hasAudioOutput ->
        WearMetronomeState(
            bpm = bpm,
            beatCount = timeSignature.noteCount,
            isPlaying = isPlaying,
            playback = playback,
            isSoundOn = isSoundOn,
            isVibrationOn = isVibrationOn,
            hasAudioOutput = hasAudioOutput,
        )
    }

    fun togglePlay() {
        if (isPlaying.value) MetronomeService.stop(application) else MetronomeService.start(application)
    }

    fun changeTempo(difference: Int) = userPreferences.metronomeBpm.edit { it + BeatsPerMinuteOffset(difference) }

    fun tapTempo() {
        bpmMeter.addTap()
        bpmMeter.calculateBpm()?.let { userPreferences.metronomeBpm.value = it }
    }

    fun setBeatCount(beatCount: Int) = userPreferences.metronomeTimeSignature.edit {
        it.copy(noteCount = beatCount.coerceIn(BEAT_COUNT_RANGE))
    }

    fun setSoundOn(isOn: Boolean) = wearPreferences.isSoundOn.set(isOn)

    fun setVibrationOn(isOn: Boolean) = wearPreferences.isVibrationOn.set(isOn)

    companion object {
        val BEAT_COUNT_RANGE = 1..16
    }
}
